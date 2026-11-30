package com.masabinhok.gati.map.routing

import android.content.Context
import android.util.Log
import com.masabinhok.gati.core.common.Polyline
import com.masabinhok.gati.core.common.RouteMath
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Maneuver
import com.masabinhok.gati.core.model.RouteEngine
import com.masabinhok.gati.core.model.RouteStep
import com.masabinhok.gati.map.pack.MapPackManager
import com.valhalla.valhalla.Valhalla
import com.valhalla.valhalla.config.ValhallaConfigFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** A computed route: its line, length, time and turn-by-turn steps. */
data class RouteResult(
    val line: List<LatLng>,
    val distanceM: Double,
    val durationS: Long,
    val steps: List<RouteStep>,
    val engine: RouteEngine,
) {
    val turnCount: Int get() = steps.count { it.maneuver.isTurn }
}

/**
 * On-device routing with Valhalla (the same engine many navigation apps use),
 * using its `motor_scooter` profile: it prefers roads a 125 cc scooter is happy
 * on and avoids motorways.
 *
 * valhalla-mobile is still pre-1.0, so every call is wrapped: if Valhalla is
 * missing or fails, we fall back to our own simple method (RouteMath). Steps
 * are stored when a route is saved, so riding never depends on this class.
 */
@Singleton
class Router @Inject constructor(
    @ApplicationContext private val context: Context,
    private val packs: MapPackManager,
) {
    private val lock = Mutex()
    private var valhalla: Valhalla? = null
    private var loadedFrom: String? = null

    /** True when a map pack with routing tiles is installed. */
    val isAvailable: Boolean get() = packs.installed.value != null

    /** Route from the first point to the last, through the ones in between. */
    suspend fun route(points: List<LatLng>): RouteResult = withContext(Dispatchers.Default) {
        require(points.size >= 2)
        val request = JSONObject()
            .put("locations", JSONArray().apply {
                points.forEachIndexed { i, p ->
                    put(JSONObject().put("lat", p.lat).put("lon", p.lng).put("type", if (i == 0 || i == points.lastIndex) "break" else "through"))
                }
            })
            .put("costing", "motor_scooter")
            .put("costing_options", SCOOTER_OPTIONS)
            .put("directions_options", JSONObject().put("units", "kilometers").put("language", "en-US"))
        // The scooter profile refuses some roads whose map tags are wrong, e.g. a
        // gravel road to a viewpoint tagged as a hiking trail. If it finds no
        // path, try the motorcycle profile, which still only uses real roads.
        val motorcycle = JSONObject(request.toString()).put("costing", "motorcycle").apply { remove("costing_options") }
        (runValhalla { it.routeRaw(request.toString()) } ?: runValhalla { it.routeRaw(motorcycle.toString()) })
            ?.let(::parse)
            ?: fallback(points, straight = true)
    }

    /**
     * Map-matching: snaps a recorded GPS track onto real roads and returns
     * proper turn instructions with street names.
     */
    suspend fun matchTrace(track: List<LatLng>): RouteResult = withContext(Dispatchers.Default) {
        require(track.size >= 2)
        val shape = RouteMath.simplify(track, 8.0)
        val request = JSONObject()
            .put("shape", JSONArray().apply { shape.forEach { put(JSONObject().put("lat", it.lat).put("lon", it.lng)) } })
            .put("costing", "motor_scooter")
            .put("costing_options", SCOOTER_OPTIONS)
            .put("shape_match", "map_snap")
            .put("directions_options", JSONObject().put("units", "kilometers").put("language", "en-US"))
        runValhalla { it.traceRouteRaw(request.toString()) }?.let(::parse)
            ?: fallback(track, straight = false)
    }

    private suspend fun runValhalla(call: (Valhalla) -> String): String? = lock.withLock {
        val engine = engine() ?: return@withLock null
        runCatching { call(engine) }
            .onFailure { Log.w(TAG, "Valhalla failed, using fallback", it) }
            .getOrNull()
    }

    private fun engine(): Valhalla? {
        val pack = packs.installed.value ?: return null
        val path = pack.routing.absolutePath
        if (loadedFrom != path) {
            runCatching { valhalla?.close() }
            valhalla = runCatching { Valhalla(context, ValhallaConfigFactory.usingTileExtract(path)) }
                .onFailure { Log.w(TAG, "Could not start Valhalla", it) }
                .getOrNull()
            loadedFrom = path
        }
        return valhalla
    }

    /** Reads Valhalla's JSON answer into our model. Lengths come in km. */
    private fun parse(json: String): RouteResult? = runCatching {
        val trip = JSONObject(json).getJSONObject("trip")
        val legs = trip.getJSONArray("legs")
        val line = ArrayList<LatLng>()
        val steps = ArrayList<RouteStep>()
        for (l in 0 until legs.length()) {
            val leg = legs.getJSONObject(l)
            val shape = Polyline.decode(leg.getString("shape"))
            val offset = line.size
            line += shape
            val maneuvers = leg.getJSONArray("maneuvers")
            for (m in 0 until maneuvers.length()) {
                val mv = maneuvers.getJSONObject(m)
                val maneuver = maneuverOf(mv.getInt("type"))
                // Skip "arrive" at intermediate legs.
                if (maneuver == Maneuver.ARRIVE && l < legs.length() - 1) continue
                if (maneuver == Maneuver.DEPART && l > 0) continue
                val at = shape[mv.optInt("begin_shape_index", 0).coerceIn(0, shape.lastIndex)]
                steps += RouteStep(
                    index = steps.size,
                    maneuver = maneuver,
                    instruction = mv.optString("instruction"),
                    street = mv.optJSONArray("street_names")?.optString(0).orEmpty(),
                    distanceM = mv.optDouble("length", 0.0) * 1000,
                    lat = at.lat,
                    lng = at.lng,
                )
            }
        }
        val summary = trip.getJSONObject("summary")
        RouteResult(line, summary.getDouble("length") * 1000, summary.getDouble("time").toLong(), steps, RouteEngine.VALHALLA)
    }.onFailure { Log.w(TAG, "Could not read Valhalla response", it) }.getOrNull()

    /**
     * No Valhalla: for a recorded track keep the GPS line and find turns from
     * heading changes; for tapped points just join them with straight lines.
     */
    private fun fallback(points: List<LatLng>, straight: Boolean): RouteResult {
        val line = if (straight) points else RouteMath.simplify(points, 5.0)
        val length = RouteMath.length(line)
        // Average Kathmandu scooter speed ≈ 20 km/h door to door.
        return RouteResult(line, length, (length / (20 / 3.6)).toLong(), RouteMath.fallbackSteps(line), RouteEngine.FALLBACK)
    }

    private companion object {
        const val TAG = "GatiRouter"

        /** A 125 cc scooter is happy at ~60–70 km/h; tell Valhalla so time estimates are realistic. */
        val SCOOTER_OPTIONS: JSONObject
            get() = JSONObject().put("motor_scooter", JSONObject().put("top_speed", 70).put("use_primary", 0.5).put("use_hills", 0.5))

        /** Valhalla's numeric manoeuvre types → our simpler set. */
        fun maneuverOf(type: Int): Maneuver = when (type) {
            1, 2, 3 -> Maneuver.DEPART
            4, 5, 6 -> Maneuver.ARRIVE
            7, 8, 17, 22 -> Maneuver.STRAIGHT
            9 -> Maneuver.SLIGHT_RIGHT
            10, 18, 20 -> Maneuver.RIGHT
            11 -> Maneuver.SHARP_RIGHT
            12, 13 -> Maneuver.U_TURN
            14 -> Maneuver.SHARP_LEFT
            15, 19, 21 -> Maneuver.LEFT
            16 -> Maneuver.SLIGHT_LEFT
            23 -> Maneuver.KEEP_RIGHT
            24 -> Maneuver.KEEP_LEFT
            25, 37, 38 -> Maneuver.MERGE
            26, 27 -> Maneuver.ROUNDABOUT
            else -> Maneuver.STRAIGHT
        }
    }
}

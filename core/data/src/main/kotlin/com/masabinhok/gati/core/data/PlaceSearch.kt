package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.common.Geo
import com.masabinhok.gati.core.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** One place found by search. */
data class SearchResult(
    val name: String,
    /** Second line: kind of place and area, e.g. "Peak · Banepa". */
    val detail: String,
    val position: LatLng,
    /** True for your own saved places (bucket list, trip ends). */
    val saved: Boolean,
)

/**
 * Finds places by name.
 *
 * - Offline: your bucket-list places and the start/end names of your trips.
 * - Online: Photon (photon.komoot.io), a free search service built on
 *   OpenStreetMap data, limited to the area the offline map covers.
 *   Only the text you typed is sent, never your location.
 */
@Singleton
class PlaceSearch @Inject constructor(
    private val places: PlaceRepository,
    private val trips: TripRepository,
) {
    suspend fun search(query: String): List<SearchResult> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val saved = saved(q)
        val online = online(q)
        // Saved places first; drop online results that duplicate one (same spot within ~100 m).
        return saved + online.filter { o -> saved.none { Geo.distanceM(it.position, o.position) < 100 } }
    }

    /** Best single match for a name, e.g. a stop from a Google link. Null if nothing found. */
    suspend fun locate(name: String): LatLng? =
        saved(name.trim()).firstOrNull()?.position ?: online(name.trim()).firstOrNull()?.position

    private suspend fun saved(q: String): List<SearchResult> {
        val fromPlaces = places.places.first().mapNotNull { p ->
            p.location?.takeIf { p.name.contains(q, ignoreCase = true) }?.let { SearchResult(p.name, SAVED_PLACE, it, saved = true) }
        }
        val fromTrips = trips.allTrips().flatMap { t ->
            listOf(t.startName to t.start, t.endName to t.end)
        }.filter { (name, _) -> name.isNotBlank() && name.contains(q, ignoreCase = true) }
            .distinctBy { it.first.lowercase() }
            .map { (name, at) -> SearchResult(name, SAVED_TRIP, at, saved = true) }
        return (fromPlaces + fromTrips).take(5)
    }

    private suspend fun online(q: String): List<SearchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://photon.komoot.io/api/?q=${URLEncoder.encode(q, "UTF-8")}&limit=8" +
                "&lat=${Geo.KATHMANDU.lat}&lon=${Geo.KATHMANDU.lng}&bbox=$AREA" +
                // English names when the app is in English; otherwise OSM's local (Nepali) names.
                (if (Locale.getDefault().language == "ne") "" else "&lang=en")
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "Gati (Android; open source)")
            }
            parsePhoton(conn.inputStream.bufferedReader().use { it.readText() })
        }.getOrDefault(emptyList())
    }

    companion object {
        /** The offline map's area (minLon,minLat,maxLon,maxLat): places outside can't be routed. */
        const val AREA = "84.85,27.35,85.85,28.05"
        const val SAVED_PLACE = "saved_place"
        const val SAVED_TRIP = "saved_trip"

        /** Reads Photon's GeoJSON answer. Kept separate so it can be unit-tested. */
        fun parsePhoton(json: String): List<SearchResult> {
            val features = JSONObject(json).optJSONArray("features") ?: return emptyList()
            return (0 until features.length()).mapNotNull { i ->
                val f = features.getJSONObject(i)
                val coords = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
                val p = f.optJSONObject("properties") ?: return@mapNotNull null
                val street = listOf(p.optString("street"), p.optString("housenumber")).filter { it.isNotBlank() }.joinToString(" ")
                val name = p.optString("name").ifBlank { street }.ifBlank { return@mapNotNull null }
                val kind = p.optString("osm_value").replace('_', ' ').replaceFirstChar { it.uppercase() }
                val area = listOf("district", "city", "county").map { p.optString(it) }.firstOrNull { it.isNotBlank() }.orEmpty()
                SearchResult(
                    name = name,
                    detail = listOf(kind, area).filter { it.isNotBlank() && it != "Yes" }.joinToString(" · "),
                    position = LatLng(coords.getDouble(1), coords.getDouble(0)),
                    saved = false,
                )
            }.distinctBy { it.name.lowercase() to (it.position.lat * 1000).toInt() to (it.position.lng * 1000).toInt() }
        }
    }
}

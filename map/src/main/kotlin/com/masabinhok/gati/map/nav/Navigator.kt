package com.masabinhok.gati.map.nav

import com.masabinhok.gati.core.common.Geo
import com.masabinhok.gati.core.common.NavEngine
import com.masabinhok.gati.core.common.NavState
import com.masabinhok.gati.core.common.Polyline
import com.masabinhok.gati.core.common.RouteMath
import com.masabinhok.gati.core.data.TripRepository
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Maneuver
import com.masabinhok.gati.core.model.RouteStep
import com.masabinhok.gati.core.model.TrackPoint
import com.masabinhok.gati.map.location.LocationSource
import com.masabinhok.gati.map.routing.Router
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Everything riding mode draws. */
data class RideState(
    val active: Boolean = false,
    val routeId: Long? = null,
    val tripId: Long? = null,
    val title: String = "",
    /** The saved route. */
    val route: List<LatLng> = emptyList(),
    /** Temporary way back to the route after you left it, if any. */
    val detour: List<LatLng> = emptyList(),
    val nav: NavState? = null,
    val me: TrackPoint? = null,
    val startedAt: Instant? = null,
    val arrived: Boolean = false,
    /** Seconds per metre recently, for the arrival-time estimate. */
    val paceSPerM: Double = 0.2,
    /** Direction of travel in degrees (from GPS, or worked out from movement). */
    val heading: Double = 0.0,
)

/**
 * Riding mode: follows a saved route turn by turn, entirely offline.
 *
 * If you leave the route (more than 40 m for 3 fixes), it asks Valhalla for a
 * way back to a point a little ahead on your saved route, rides you along that
 * detour, then continues on the saved route. If routing isn't possible, the
 * screen still shows a straight arrow back to the route.
 */
@Singleton
class Navigator @Inject constructor(
    private val location: LocationSource,
    private val trips: TripRepository,
    private val router: Router,
    private val voice: Voice,
) {
    private val _state = MutableStateFlow(RideState())
    val state: StateFlow<RideState> = _state.asStateFlow()

    private var job: Job? = null
    private var engine: NavEngine? = null
    private var mainLine: List<LatLng> = emptyList()
    private var mainSteps: List<RouteStep> = emptyList()
    private var lastReroute = Instant.EPOCH
    private var rerouting = false

    fun start(scope: CoroutineScope, routeId: Long) {
        if (job != null && _state.value.routeId == routeId) return
        stop()
        job = scope.launch {
            val route = trips.route(routeId) ?: return@launch
            mainLine = Polyline.decode(route.polyline)
            mainSteps = trips.steps(routeId)
            if (mainLine.size < 2) return@launch
            engine = NavEngine(mainLine, mainSteps)
            val trip = trips.allTrips().firstOrNull { it.id == route.tripId }
            _state.value = RideState(
                active = true, routeId = routeId, tripId = route.tripId,
                title = trip?.endName?.ifBlank { null } ?: trip?.name ?: route.name,
                route = mainLine, startedAt = Instant.now(),
            )
            voice.start()
            location.updates(1_000).collect { fix -> onFix(scope, fix) }
        }
    }

    private fun onFix(scope: CoroutineScope, fix: TrackPoint) {
        if (fix.accuracyM > 40f) { _state.update { it.copy(me = fix) }; return }
        val e = engine ?: return
        val nav = e.update(fix.latLng)
        nav.announcement?.let { voice.say(NavEngine.spoken(it)) }
        _state.update { s ->
            val pace = s.me?.let { prev ->
                val d = Geo.distanceM(prev.latLng, fix.latLng)
                val t = Duration.between(prev.at, fix.at).toMillis() / 1000.0
                if (d > 2 && t > 0) 0.9 * s.paceSPerM + 0.1 * (t / d) else s.paceSPerM
            } ?: s.paceSPerM
            // Prefer the GPS bearing; otherwise use the direction we actually moved.
            val heading = fix.bearing?.toDouble()
                ?: s.me?.takeIf { Geo.distanceM(it.latLng, fix.latLng) > 3 }?.let { RouteMath.bearing(it.latLng, fix.latLng) }
                ?: s.heading
            s.copy(nav = nav, me = fix, paceSPerM = pace, heading = heading)
        }
        if (nav.offRoute) maybeReroute(scope, fix.latLng)
        if (nav.arrived && !_state.value.arrived) arrive(scope)
    }

    /** Builds a way back onto the saved route, at most every 15 seconds. */
    private fun maybeReroute(scope: CoroutineScope, from: LatLng) {
        if (rerouting || Duration.between(lastReroute, Instant.now()).seconds < 15) return
        rerouting = true
        lastReroute = Instant.now()
        scope.launch {
            try {
                val cumulative = RouteMath.cumulative(mainLine)
                val nearest = RouteMath.project(mainLine, from, cumulative)
                // Rejoin ~150 m ahead of the nearest point, so we don't send you backwards.
                val targetAlong = (nearest.alongM + 150).coerceAtMost(cumulative.last())
                val idx = cumulative.indexOfFirst { it >= targetAlong }.coerceAtLeast(1)
                val target = mainLine[idx]
                val back = router.route(listOf(from, target))
                val rest = mainLine.drop(idx)
                val line = back.line + rest
                val restSteps = mainSteps.filter { s ->
                    RouteMath.project(mainLine, LatLng(s.lat, s.lng), cumulative).alongM >= cumulative[idx]
                }
                val steps = back.steps.filter { it.maneuver != Maneuver.ARRIVE } + restSteps
                engine = NavEngine(line, steps.mapIndexed { i, s -> s.copy(index = i) })
                _state.update { it.copy(detour = back.line) }
                voice.say("Rerouting")
            } finally {
                rerouting = false
            }
        }
    }

    private fun arrive(scope: CoroutineScope) {
        _state.update { it.copy(arrived = true) }
        voice.say("You have arrived")
        scope.launch { saveRun() }
    }

    /** Remembers how long this trip took (for "usual time"). */
    private suspend fun saveRun() {
        val s = _state.value
        val tripId = s.tripId ?: return
        val start = s.startedAt ?: return
        val seconds = Duration.between(start, Instant.now()).seconds
        if (seconds > 60) trips.addRun(tripId, s.routeId, start, seconds)
    }

    fun stop() {
        job?.cancel()
        job = null
        engine = null
        voice.stop()
        _state.value = RideState()
    }
}

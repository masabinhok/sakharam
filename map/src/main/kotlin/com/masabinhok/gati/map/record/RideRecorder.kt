package com.masabinhok.gati.map.record

import com.masabinhok.gati.core.common.Geo
import com.masabinhok.gati.core.common.Polyline
import com.masabinhok.gati.core.common.RouteMath
import com.masabinhok.gati.core.data.TripRepository
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Ride
import com.masabinhok.gati.core.model.TrackPoint
import com.masabinhok.gati.map.location.LocationSource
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

/** What the recording screen and notification show. */
data class RecorderState(
    val recording: Boolean = false,
    val rideId: Long? = null,
    val startedAt: Instant? = null,
    val distanceM: Double = 0.0,
    val movingTimeS: Long = 0,
    val speedMps: Float = 0f,
    val maxSpeedMps: Float = 0f,
    /** Simplified line for drawing on the map. */
    val line: List<LatLng> = emptyList(),
    val last: TrackPoint? = null,
    /** Set when recording stops: the ride to save. */
    val finishedRideId: Long? = null,
)

/**
 * Records a ride. Owned by RideRecorderService (which keeps it alive with the
 * screen off) and observed by the UI through [state].
 *
 * Points are saved to the database in batches of 10, so even if the phone kills
 * the app mid-ride, almost nothing is lost.
 */
@Singleton
class RideRecorder @Inject constructor(
    private val location: LocationSource,
    private val trips: TripRepository,
) {
    private val _state = MutableStateFlow(RecorderState())
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    private var job: Job? = null
    private val buffer = mutableListOf<TrackPoint>()

    fun start(scope: CoroutineScope) {
        if (job != null) return
        job = scope.launch {
            val now = Instant.now()
            val rideId = trips.startRide(now)
            _state.value = RecorderState(recording = true, rideId = rideId, startedAt = now)
            location.updates(1_000).collect { p -> onFix(rideId, p) }
        }
    }

    private suspend fun onFix(rideId: Long, p: TrackPoint) {
        buffer += p
        if (buffer.size >= 10) flush(rideId)
        _state.update { s ->
            if (p.accuracyM > 25f) return@update s.copy(last = p) // too inaccurate to count
            val prev = s.last?.takeIf { it.accuracyM <= 25f }
            val step = prev?.let { Geo.distanceM(it.latLng, p.latLng) } ?: 0.0
            val dt = prev?.let { Duration.between(it.at, p.at).seconds } ?: 0
            // Only count real movement (> 3 m and slower than 120 km/h).
            val moving = step > 3 && dt > 0 && step / dt < 33
            val speed = p.speedMps ?: if (dt > 0) (step / dt).toFloat() else 0f
            val line = if (moving || s.line.isEmpty()) appendThinned(s.line, p.latLng) else s.line
            s.copy(
                distanceM = s.distanceM + if (moving) step else 0.0,
                movingTimeS = s.movingTimeS + if (moving) dt else 0,
                speedMps = speed,
                maxSpeedMps = maxOf(s.maxSpeedMps, if (moving) speed else 0f),
                line = line,
                last = p,
            )
        }
    }

    private fun appendThinned(line: List<LatLng>, p: LatLng): List<LatLng> =
        if (line.isNotEmpty() && Geo.distanceM(line.last(), p) < 5) line else line + p

    private suspend fun flush(rideId: Long) {
        if (buffer.isEmpty()) return
        val batch = buffer.toList()
        buffer.clear()
        trips.addPoints(rideId, batch)
    }

    /** Stops recording and finalises the ride. Returns its id (or null if nothing was recorded). */
    suspend fun stop(): Long? {
        job?.cancel()
        job = null
        val s = _state.value
        val rideId = s.rideId ?: return null
        flush(rideId)
        val clean = RouteMath.cleanTrack(trips.ridePoints(rideId))
        if (clean.size < 2) {
            trips.deleteRide(rideId)
            _state.value = RecorderState()
            return null
        }
        trips.finishRide(
            Ride(
                id = rideId, startedAt = s.startedAt ?: clean.first().at, endedAt = Instant.now(),
                distanceM = RouteMath.length(clean.map { it.latLng }), movingTimeS = s.movingTimeS,
                maxSpeedMps = s.maxSpeedMps, polyline = Polyline.encode(clean.map { it.latLng }),
            ),
        )
        _state.value = RecorderState(finishedRideId = rideId)
        return rideId
    }

    fun consumeFinished() = _state.update { it.copy(finishedRideId = null) }
}

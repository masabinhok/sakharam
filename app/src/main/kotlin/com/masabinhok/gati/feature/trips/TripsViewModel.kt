package com.masabinhok.gati.feature.trips

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.masabinhok.gati.core.common.Polyline
import com.masabinhok.gati.core.common.RouteMath
import com.masabinhok.gati.core.data.TripRepository
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.MapErrorReport
import com.masabinhok.gati.core.model.MapErrorType
import com.masabinhok.gati.core.model.Ride
import com.masabinhok.gati.core.model.Route
import com.masabinhok.gati.core.model.RouteSource
import com.masabinhok.gati.core.model.RouteStep
import com.masabinhok.gati.core.model.Trip
import com.masabinhok.gati.core.model.TripWithRoutes
import com.masabinhok.gati.map.record.RecorderState
import com.masabinhok.gati.map.record.RideRecorder
import com.masabinhok.gati.map.record.RideRecorderService
import com.masabinhok.gati.map.routing.RouteResult
import com.masabinhok.gati.map.routing.Router
import com.masabinhok.gati.ui.navigation.SaveRideRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Trips, routes, recording and map reports. Shared by the trip screens. */
@HiltViewModel
class TripsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: TripRepository,
    private val recorder: RideRecorder,
) : ViewModel() {
    val trips: StateFlow<List<TripWithRoutes>?> = repository.trips.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val rides: StateFlow<List<Ride>> = repository.rides.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val mapErrors: StateFlow<List<MapErrorReport>> = repository.mapErrors.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recording: StateFlow<RecorderState> = recorder.state

    fun steps(routeId: Long): Flow<List<RouteStep>> = repository.observeSteps(routeId)

    fun startRecording() = RideRecorderService.start(context)
    fun stopRecording() = RideRecorderService.stop(context)
    fun consumeFinished() = recorder.consumeFinished()

    fun renameRoute(id: Long, name: String) = viewModelScope.launch { repository.renameRoute(id, name) }
    fun deleteRoute(id: Long) = viewModelScope.launch { repository.deleteRoute(id) }
    fun renameTrip(trip: Trip, name: String) = viewModelScope.launch { repository.saveTrip(trip.copy(name = name)) }
    fun deleteTrip(id: Long) = viewModelScope.launch { repository.deleteTrip(id) }
    fun setDaily(id: Long?) = viewModelScope.launch { repository.setDaily(id) }

    fun reportMapError(at: LatLng, type: MapErrorType, note: String) =
        viewModelScope.launch { repository.addMapError(MapErrorReport(location = at, type = type, note = note)) }
    fun deleteMapError(id: Long) = viewModelScope.launch { repository.deleteMapError(id) }
}

/** Where the new route goes: an existing trip, or a new one. */
sealed interface TripChoice {
    data class Existing(val tripId: Long) : TripChoice
    data class New(val from: String, val to: String) : TripChoice
}

/** After you stop recording: map-match the track and save it as a route. */
@HiltViewModel
class SaveRideViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: TripRepository,
    private val router: Router,
) : ViewModel() {

    data class State(
        val processing: Boolean = true,
        val rawLine: List<LatLng> = emptyList(),
        val result: RouteResult? = null,
        val trips: List<Trip> = emptyList(),
        /** Existing trip with the same start and end (within 150 m), if any. */
        val suggested: Trip? = null,
        val ride: Ride? = null,
    )

    val rideId: Long = savedStateHandle.toRoute<SaveRideRoute>().rideId
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val ride = repository.ride(rideId)
            val line = ride?.polyline?.let(Polyline::decode).orEmpty()
            val trips = repository.allTrips()
            _state.value = State(processing = line.size >= 2, rawLine = line, trips = trips, ride = ride)
            if (line.size < 2) return@launch
            // Snap the GPS track onto OpenStreetMap roads to get turn instructions.
            val result = router.matchTrace(line)
            val suggested = RouteMath.matchingTrip(trips, line.first(), line.last())
            _state.value = _state.value.copy(processing = false, result = result, suggested = suggested)
        }
    }

    fun save(name: String, choice: TripChoice, onSaved: (tripId: Long) -> Unit) = viewModelScope.launch {
        val s = _state.value
        val result = s.result ?: return@launch
        val line = result.line.ifEmpty { s.rawLine }
        val tripId = when (choice) {
            is TripChoice.Existing -> choice.tripId
            is TripChoice.New -> repository.saveTrip(
                Trip(
                    name = "${choice.from.ifBlank { "Start" }} → ${choice.to.ifBlank { "End" }}",
                    start = line.first(), end = line.last(), startName = choice.from, endName = choice.to,
                ),
            )
        }
        repository.saveRoute(
            Route(
                tripId = tripId, name = name, source = RouteSource.RECORDED, engine = result.engine,
                distanceM = result.distanceM,
                // A recorded ride knows its real moving time; prefer it.
                durationS = s.ride?.movingTimeS?.takeIf { it > 0 } ?: result.durationS,
                turnCount = result.turnCount, polyline = Polyline.encode(line), rideId = rideId,
            ),
            result.steps,
        )
        onSaved(tripId)
    }

    fun discard(onDone: () -> Unit) = viewModelScope.launch {
        repository.deleteRide(rideId)
        onDone()
    }
}

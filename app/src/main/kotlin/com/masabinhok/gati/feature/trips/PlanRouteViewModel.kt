package com.masabinhok.gati.feature.trips

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.masabinhok.gati.core.common.GoogleMapsLink
import com.masabinhok.gati.core.common.Polyline
import com.masabinhok.gati.core.common.RouteMath
import com.masabinhok.gati.core.data.LinkExpander
import com.masabinhok.gati.core.data.TripRepository
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Route
import com.masabinhok.gati.core.model.RouteSource
import com.masabinhok.gati.core.model.Trip
import com.masabinhok.gati.map.routing.RouteResult
import com.masabinhok.gati.map.routing.Router
import com.masabinhok.gati.ui.navigation.PlanRouteRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.masabinhok.gati.core.data.PlaceSearch
import com.masabinhok.gati.core.data.SearchResult
import com.masabinhok.gati.map.location.LocationSource
import javax.inject.Inject

/** A point on the plan: where it is, a name if we know one, and whether it's your current position. */
data class PlanPoint(val position: LatLng, val name: String = "", val isMe: Boolean = false)

/**
 * "Plan a route": tap start, end and via points on the map, or import them
 * from a Google Maps link, then let Valhalla route it on the phone.
 */
@HiltViewModel
class PlanRouteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val router: Router,
    private val expander: LinkExpander,
    private val trips: TripRepository,
    private val search: PlaceSearch,
    private val location: LocationSource,
) : ViewModel() {

    data class State(
        val points: List<PlanPoint> = emptyList(),
        val result: RouteResult? = null,
        val computing: Boolean = false,
        val source: RouteSource = RouteSource.TAPPED,
        /** Names from a link that had no position: you tap them in order. */
        val pendingNames: List<String> = emptyList(),
        /** null = fine, else a short reason ("offline", "unreadable"). */
        val linkProblem: String? = null,
        val suggested: Trip? = null,
        /** What's typed in the search box, and what it found. */
        val query: String = "",
        val results: List<SearchResult> = emptyList(),
        val searching: Boolean = false,
        /** Your last known position, for showing how far each result is. */
        val here: LatLng? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        savedStateHandle.toRoute<PlanRouteRoute>().link?.let(::importLink)
    }

    /** Each tap adds a point: the 1st is the start, the newest is always the end. */
    fun tap(p: LatLng) = _state.update { s ->
        val name = s.pendingNames.firstOrNull().orEmpty()
        s.copy(points = s.points + PlanPoint(p, name), pendingNames = s.pendingNames.drop(1), result = null)
    }

    private var searchJob: Job? = null

    init {
        viewModelScope.launch { location.current()?.let { p -> _state.update { it.copy(here = p) } } }
    }

    /** Search as you type, waiting for a short pause so we don't search every letter. */
    fun setQuery(q: String) {
        _state.update { it.copy(query = q) }
        searchJob?.cancel()
        if (q.trim().length < 2) {
            _state.update { it.copy(results = emptyList(), searching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(400)
            _state.update { it.copy(searching = true) }
            val found = search.search(q)
            _state.update { it.copy(results = found, searching = false) }
        }
    }

    /**
     * Picks a search result. On an empty plan it becomes the destination and
     * your current position (if Gati may use it) the start, then it routes.
     */
    fun pick(result: SearchResult) = viewModelScope.launch {
        searchJob?.cancel()
        _state.update { it.copy(query = "", results = emptyList(), searching = false) }
        if (_state.value.points.isEmpty()) {
            location.current()?.let { here -> _state.update { it.copy(points = listOf(PlanPoint(here, isMe = true))) } }
        }
        _state.update { it.copy(points = it.points + PlanPoint(result.position, result.name), result = null) }
        if (_state.value.points.size >= 2) calculate()
    }

    fun undo() = _state.update { it.copy(points = it.points.dropLast(1), result = null) }
    fun clear() { _state.value = State() }

    fun importLink(text: String) {
        val url = GoogleMapsLink.extractUrl(text) ?: text.trim()
        viewModelScope.launch {
            _state.update { it.copy(computing = true, linkProblem = null) }
            val full = if (GoogleMapsLink.isShortLink(url)) expander.expand(url) else url
            if (full == null) {
                _state.update { it.copy(computing = false, linkProblem = "offline") }
                return@launch
            }
            // Stops that came with only a name: look them up (saved places, then online search).
            val stops = GoogleMapsLink.parse(full).map { stop ->
                val name = stop.name
                if (stop.position == null && name != null) stop.copy(position = search.locate(name)) else stop
            }
            val known = stops.takeWhile { it.position != null }.map { PlanPoint(it.position!!, it.name.orEmpty()) }
            val pending = stops.drop(known.size).map { it.name ?: "?" }
            _state.update {
                State(
                    points = known, source = RouteSource.GOOGLE_LINK, pendingNames = pending,
                    linkProblem = if (stops.isEmpty()) "unreadable" else if (pending.isNotEmpty()) "names" else null,
                )
            }
            if (GoogleMapsLink.isComplete(stops)) calculate()
        }
    }

    fun calculate() {
        val pts = _state.value.points.map { it.position }
        if (pts.size < 2) return
        viewModelScope.launch {
            _state.update { it.copy(computing = true) }
            val result = router.route(pts)
            val suggested = RouteMath.matchingTrip(trips.allTrips(), pts.first(), pts.last())
            _state.update { it.copy(computing = false, result = result, suggested = suggested) }
        }
    }

    fun save(name: String, choice: TripChoice, onSaved: (Long) -> Unit) = viewModelScope.launch {
        val s = _state.value
        val r = s.result ?: return@launch
        val pts = s.points
        val tripId = when (choice) {
            is TripChoice.Existing -> choice.tripId
            is TripChoice.New -> trips.saveTrip(
                Trip(
                    name = "${choice.from.ifBlank { pts.first().name.ifBlank { "Start" } }} → ${choice.to.ifBlank { pts.last().name.ifBlank { "End" } }}",
                    start = pts.first().position, end = pts.last().position,
                    startName = choice.from.ifBlank { pts.first().name }, endName = choice.to.ifBlank { pts.last().name },
                ),
            )
        }
        trips.saveRoute(
            Route(
                tripId = tripId, name = name, source = s.source, engine = r.engine, distanceM = r.distanceM,
                durationS = r.durationS, turnCount = r.turnCount, polyline = Polyline.encode(r.line),
                vias = pts.drop(1).dropLast(1).map { it.position },
            ),
            r.steps,
        )
        onSaved(tripId)
    }
}

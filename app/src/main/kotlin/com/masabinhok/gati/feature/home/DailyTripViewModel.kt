package com.masabinhok.gati.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.core.common.usualDurationS
import com.masabinhok.gati.core.data.TripRepository
import com.masabinhok.gati.core.model.Route
import com.masabinhok.gati.core.model.Trip
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalTime
import javax.inject.Inject

/** Your pinned daily trip, its best route and how long it usually takes. */
data class DailyTrip(val trip: Trip, val route: Route, val usualS: Long)

@HiltViewModel
class DailyTripViewModel @Inject constructor(repository: TripRepository) : ViewModel() {
    val daily: StateFlow<DailyTrip?> = repository.trips.map { trips ->
        val t = trips.firstOrNull { it.trip.isDaily } ?: return@map null
        // The route you'd usually take: the quickest one.
        val route = t.routes.minByOrNull { it.durationS } ?: return@map null
        val usual = usualDurationS(repository.runDurations(t.trip.id), LocalTime.now().hour) ?: route.durationS
        DailyTrip(t.trip, route, usual)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

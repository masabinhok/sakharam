package com.masabinhok.gati.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.core.common.Geo
import com.masabinhok.gati.core.data.Weather
import com.masabinhok.gati.core.data.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Weather for the Home screen: fetched only when online; hidden otherwise. */
@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val weather: WeatherRepository,
) : ViewModel() {
    private val _now = MutableStateFlow<Weather?>(null)
    val now: StateFlow<Weather?> = _now.asStateFlow()

    init {
        viewModelScope.launch {
            // The valley's weather is much the same everywhere, so we ask for
            // central Kathmandu: instant (no GPS wait) and your location stays private.
            _now.value = weather.current(Geo.KATHMANDU)
        }
    }
}

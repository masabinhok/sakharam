package com.masabinhok.gati.feature.trips

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.Polyline
import com.masabinhok.gati.feature.mappack.OfflineMap
import com.masabinhok.gati.feature.rides.RidesViewModel
import com.masabinhok.gati.map.DefaultCamera
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapLine
import com.masabinhok.gati.map.MapPin

/** Every bucket-list place (sage = visited) and every recorded ride, on one map. */
@Composable
fun MemoriesMapScreen(
    onBack: () -> Unit,
    onGetMap: () -> Unit,
    rides: RidesViewModel = hiltViewModel(),
    trips: TripsViewModel = hiltViewModel(),
) {
    val state by rides.state.collectAsStateWithLifecycle()
    val rideList by trips.rides.collectAsStateWithLifecycle()
    val visited = MaterialTheme.colorScheme.secondary
    val todo = MaterialTheme.colorScheme.primary
    val pins = state.places.mapNotNull { c -> c.place.location?.let { MapPin("p${c.place.id}", it, if (c.place.visited) visited else todo, c.place.name) } }
    val lines = rideList.map { MapLine("ride${it.id}", Polyline.decode(it.polyline), visited.copy(alpha = 0.7f), 3f) }
    Box(Modifier.fillMaxSize()) {
        OfflineMap(
            modifier = Modifier.fillMaxSize(),
            lines = lines,
            pins = pins,
            camera = pins.map { it.point }.takeIf { it.isNotEmpty() }?.let { MapCamera.Fit(it, 160) } ?: DefaultCamera,
            onGetMap = onGetMap,
        )
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
        }
    }
}

package com.masabinhok.gati.feature.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.RouteEngine
import com.masabinhok.gati.feature.mappack.OfflineMap
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapLine
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km

/** After a ride: see the matched route, name it, and file it under a trip. */
@Composable
fun SaveRideScreen(
    onSaved: (tripId: Long) -> Unit,
    onDiscarded: () -> Unit,
    onGetMap: () -> Unit,
    viewModel: SaveRideViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    var name by rememberSaveable { mutableStateOf("") }
    var useSuggested by rememberSaveable { mutableStateOf(true) }
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    val defaultName = stringResource(R.string.route_default_name)
    LaunchedEffect(Unit) { if (name.isEmpty()) name = defaultName }
    val result = s.result
    val line = result?.line?.ifEmpty { null } ?: s.rawLine

    GatiScaffold(
        title = stringResource(R.string.save_ride_title),
        subtitle = s.ride?.let { f.km(it.distanceM / 1000) },
        bottomBar = {
            BottomActionBar {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { viewModel.discard(onDiscarded) }) { Text(stringResource(R.string.save_ride_discard), color = MaterialTheme.colorScheme.error) }
                    Spacer(Modifier.weight(1f))
                    PrimaryButton(
                        stringResource(R.string.action_save), icon = Icons.Rounded.Check, enabled = result != null,
                        modifier = Modifier.weight(2f),
                        onClick = {
                            haptics.confirm()
                            val suggested = s.suggested
                            val choice = if (suggested != null && useSuggested) TripChoice.Existing(suggested.id) else TripChoice.New(from.trim(), to.trim())
                            viewModel.save(name.trim().ifBlank { defaultName }, choice, onSaved)
                        },
                    )
                }
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OfflineMap(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.3f).clip(MaterialTheme.shapes.large),
                    lines = listOf(MapLine("raw", s.rawLine, MaterialTheme.colorScheme.outline, 3f), MapLine("matched", line, MaterialTheme.colorScheme.primary, 5f)),
                    camera = MapCamera.Fit(line, 80),
                    onGetMap = onGetMap,
                )
            }
            item {
                GatiCard {
                    if (s.processing) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.height(24.dp))
                            Spacer(Modifier.padding(start = 12.dp))
                            Text(stringResource(R.string.save_ride_matching))
                        }
                    } else if (result != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusChip(f.km(result.distanceM / 1000), Tone.NEUTRAL)
                            StatusChip(stringResource(R.string.route_turns_n, f.number(result.turnCount)), Tone.NEUTRAL)
                            StatusChip(
                                stringResource(if (result.engine == RouteEngine.VALHALLA) R.string.route_engine_valhalla else R.string.route_engine_fallback),
                                if (result.engine == RouteEngine.VALHALLA) Tone.GOOD else Tone.ATTENTION,
                            )
                        }
                    }
                }
            }
            item {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.route_name)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            }
            item {
                GatiCard {
                    Text(stringResource(R.string.save_ride_trip), style = MaterialTheme.typography.titleMedium)
                    val suggested = s.suggested
                    if (suggested != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(useSuggested, { useSuggested = true })
                            Text(stringResource(R.string.save_ride_add_to, suggested.name))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(!useSuggested, { useSuggested = false })
                            Text(stringResource(R.string.save_ride_new_trip))
                        }
                    }
                    if (suggested == null || !useSuggested) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(from, { from = it }, label = { Text(stringResource(R.string.trip_from)) }, placeholder = { Text(stringResource(R.string.trip_from_hint)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(to, { to = it }, label = { Text(stringResource(R.string.trip_to)) }, placeholder = { Text(stringResource(R.string.trip_to_hint)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

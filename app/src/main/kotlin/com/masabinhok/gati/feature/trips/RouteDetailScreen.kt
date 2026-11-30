package com.masabinhok.gati.feature.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.Polyline
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.MapErrorType
import com.masabinhok.gati.feature.mappack.OfflineMap
import com.masabinhok.gati.feature.tracker.ConfirmDeleteDialog
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapLine
import com.masabinhok.gati.map.MapPin
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.TextEditSheet
import com.masabinhok.gati.ui.common.km

/**
 * One route: the line on the map, every turn as a list, and a Ride button.
 * Long-press the map to report a mistake in OpenStreetMap.
 */
@Composable
fun RouteDetailScreen(
    routeId: Long,
    onBack: () -> Unit,
    onRide: (Long) -> Unit,
    onGetMap: () -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val route = trips?.flatMap { it.routes }?.firstOrNull { it.id == routeId }
    val stepsFlow = remember(routeId) { viewModel.steps(routeId) }
    val steps by stepsFlow.collectAsStateWithLifecycle(emptyList())
    val f = LocalDateFormatter.current
    var rename by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var reportAt by remember { mutableStateOf<LatLng?>(null) }
    if (route == null) {
        if (trips != null) LaunchedEffect(Unit) { onBack() }
        return
    }
    val line = remember(route.polyline) { Polyline.decode(route.polyline) }

    GatiScaffold(
        title = route.name,
        subtitle = "${f.km(route.distanceM / 1000)} · ${minutes(route.durationS, f)}",
        onBack = onBack,
        actions = {
            IconButton(onClick = { rename = true }) { Icon(Icons.Rounded.Edit, stringResource(R.string.route_rename)) }
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, stringResource(R.string.action_delete)) }
        },
        bottomBar = { BottomActionBar { PrimaryButton(stringResource(R.string.route_ride), icon = Icons.Rounded.Navigation, onClick = { onRide(routeId) }) } },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                OfflineMap(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.2f).clip(MaterialTheme.shapes.large),
                    lines = listOf(MapLine("route", line, MaterialTheme.colorScheme.primary, 6f)),
                    pins = steps.filter { it.maneuver.isTurn }.map { MapPin("s${it.index}", LatLng(it.lat, it.lng), MaterialTheme.colorScheme.secondary) },
                    camera = MapCamera.Fit(line),
                    onLongPress = { reportAt = it },
                    onGetMap = onGetMap,
                )
                Text(stringResource(R.string.route_report_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
            }
            item { SectionHeader(stringResource(R.string.route_steps, f.number(steps.size))) }
            itemsIndexed(steps, key = { _, s -> s.index }) { _, s ->
                RowGroup {
                    ListRow(
                        title = s.displayText(),
                        value = if (s.distanceM > 0) f.km(s.distanceM / 1000).let { km -> if (s.distanceM < 1000) f.digits("${s.distanceM.toInt()} m") else km } else null,
                        icon = s.maneuver.icon,
                    )
                }
            }
        }
    }

    if (rename) TextEditSheet(stringResource(R.string.route_rename), route.name, onDismiss = { rename = false }, onSave = { viewModel.renameRoute(routeId, it.ifBlank { route.name }); rename = false })
    if (confirmDelete) ConfirmDeleteDialog(onDismiss = { confirmDelete = false }, onConfirm = { viewModel.deleteRoute(routeId); confirmDelete = false; onBack() })
    reportAt?.let { at -> ReportSheet(onDismiss = { reportAt = null }, onSave = { type, note -> viewModel.reportMapError(at, type, note); reportAt = null }) }
}

/** "What's wrong here?" sheet for map mistakes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(onDismiss: () -> Unit, onSave: (MapErrorType, String) -> Unit) {
    val haptics = rememberHaptics()
    var type by remember { mutableStateOf(MapErrorType.MISSING_ROAD) }
    var note by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding()) {
            Text(stringResource(R.string.report_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MapErrorType.entries.forEach { t -> FilterChip(t == type, { haptics.tick(); type = t }, label = { Text(t.label()) }) }
            }
            OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.field_note)) }, minLines = 2, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            PrimaryButton(stringResource(R.string.action_save), onClick = { haptics.confirm(); onSave(type, note.trim()) })
        }
    }
}

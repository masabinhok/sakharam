package com.masabinhok.gati.feature.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.Polyline
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Route
import com.masabinhok.gati.feature.mappack.OfflineMap
import com.masabinhok.gati.feature.tracker.ConfirmDeleteDialog
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapLine
import com.masabinhok.gati.map.MapPin
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km

/** One trip: all its routes on a map, a comparison table, and the route list. */
@Composable
fun TripDetailScreen(
    tripId: Long,
    onBack: () -> Unit,
    onOpenRoute: (Long) -> Unit,
    onGetMap: () -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val t = trips?.firstOrNull { it.trip.id == tripId }
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    if (t == null) {
        if (trips != null) LaunchedEffect(Unit) { onBack() }
        return
    }
    val routes = t.routes
    val lines = routes.mapIndexed { i, r -> MapLine("r${r.id}", Polyline.decode(r.polyline), RouteColors[i % RouteColors.size], if (i == 0) 6f else 4f) }

    GatiScaffold(
        title = t.trip.name,
        subtitle = pluralStringResource(R.plurals.trip_routes_n, routes.size, f.number(routes.size)),
        onBack = onBack,
        actions = {
            IconButton(onClick = { haptics.toggle(!t.trip.isDaily); viewModel.setDaily(if (t.trip.isDaily) null else t.trip.id) }) {
                Icon(if (t.trip.isDaily) Icons.Rounded.PushPin else Icons.Outlined.PushPin, stringResource(R.string.trip_pin_daily))
            }
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, stringResource(R.string.action_delete)) }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OfflineMap(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.2f).clip(MaterialTheme.shapes.large),
                    lines = lines.reversed(), // first route drawn on top
                    pins = listOf(
                        MapPin("start", t.trip.start, MaterialTheme.colorScheme.secondary, t.trip.startName),
                        MapPin("end", t.trip.end, MaterialTheme.colorScheme.primary, t.trip.endName),
                    ),
                    camera = MapCamera.Fit(lines.flatMap { it.points }.ifEmpty { listOf(t.trip.start, t.trip.end) }),
                    onGetMap = onGetMap,
                )
            }
            if (routes.size >= 2) item { CompareTable(routes) }
            item { SectionHeader(stringResource(R.string.trip_routes)) }
            item {
                RowGroup {
                    routes.forEachIndexed { i, r ->
                        if (i > 0) RowDivider()
                        ListRow(
                            title = r.name,
                            value = "${f.km(r.distanceM / 1000)} · ${minutes(r.durationS, f)} · ${stringResource(R.string.route_turns_n, f.number(r.turnCount))}",
                            icon = r.source.icon,
                            iconTint = RouteColors[i % RouteColors.size],
                            onClick = { onOpenRoute(r.id) },
                        )
                    }
                }
            }
        }
    }
    if (confirmDelete) ConfirmDeleteDialog(onDismiss = { confirmDelete = false }, onConfirm = { viewModel.deleteTrip(tripId); confirmDelete = false })
}

/** Distance, time and turns side by side; the best value in each column is bold. */
@Composable
private fun CompareTable(routes: List<Route>) {
    val f = LocalDateFormatter.current
    val bestDist = routes.minOf { it.distanceM }
    val bestTime = routes.minOf { it.durationS }
    val bestTurns = routes.minOf { it.turnCount }
    GatiCard {
        Text(stringResource(R.string.trip_compare), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.padding(top = 8.dp)) {
            Spacer(Modifier.weight(1.6f))
            Header(stringResource(R.string.trip_col_distance)); Header(stringResource(R.string.trip_col_time)); Header(stringResource(R.string.trip_col_turns))
        }
        routes.forEachIndexed { i, r ->
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1.6f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(RouteColors[i % RouteColors.size]))
                    Spacer(Modifier.width(8.dp))
                    Text(r.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                }
                Cell(f.km(r.distanceM / 1000), r.distanceM == bestDist)
                Cell(minutes(r.durationS, f), r.durationS == bestTime)
                Cell(f.number(r.turnCount), r.turnCount == bestTurns)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Header(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))

@Composable
private fun androidx.compose.foundation.layout.RowScope.Cell(text: String, best: Boolean) =
    Text(
        text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
        fontWeight = if (best) FontWeight.Bold else FontWeight.Normal,
        color = if (best) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
    )

/** "23 min" */
@Composable
fun minutes(seconds: Long, f: com.masabinhok.gati.core.common.DateFormatter): String =
    stringResource(R.string.duration_min, f.number(((seconds + 30) / 60).coerceAtLeast(1)))

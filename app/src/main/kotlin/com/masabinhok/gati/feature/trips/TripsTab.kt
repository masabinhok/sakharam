package com.masabinhok.gati.feature.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.EmptyState
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.SecondaryButton
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km

/** Rides → Trips: every A→B journey and how many ways you know to get there. */
@Composable
fun TripsTab(
    padding: PaddingValues,
    onRecord: () -> Unit,
    onPlan: () -> Unit,
    onOpenTrip: (Long) -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val rec by viewModel.recording.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    LazyColumn(contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "record") {
            PrimaryButton(
                text = stringResource(if (rec.recording) R.string.record_in_progress else R.string.record_start),
                icon = Icons.Rounded.FiberManualRecord,
                onClick = onRecord,
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton(
                text = stringResource(R.string.plan_title),
                icon = Icons.Rounded.AltRoute,
                onClick = onPlan,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (trips?.isEmpty() == true) {
            item { EmptyState(Icons.Rounded.Route, stringResource(R.string.trips_empty_title), stringResource(R.string.trips_empty_body)) }
        }
        items(trips.orEmpty(), key = { it.trip.id }) { t ->
            GatiCard(onClick = { onOpenTrip(t.trip.id) }) {
                Text(t.trip.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip(pluralStringResource(R.plurals.trip_routes_n, t.routes.size, f.number(t.routes.size)), Tone.NEUTRAL)
                    t.routes.minOfOrNull { it.distanceM }?.let { StatusChip(f.km(it / 1000), Tone.NEUTRAL) }
                    if (t.trip.isDaily) StatusChip(stringResource(R.string.trip_daily), Tone.ATTENTION)
                }
            }
        }
    }
}



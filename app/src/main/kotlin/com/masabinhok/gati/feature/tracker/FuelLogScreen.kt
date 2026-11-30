package com.masabinhok.gati.feature.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.EmptyState
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.kmpl
import com.masabinhok.gati.ui.common.litres
import com.masabinhok.gati.ui.common.money
import java.time.ZoneId

/** Every fill-up, newest first, with this month's spend and average mileage on top. */
@Composable
fun FuelLogScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenMileage: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current

    GatiScaffold(
        title = stringResource(R.string.feature_fuel),
        subtitle = stringResource(R.string.fuel_subtitle),
        onBack = onBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text(stringResource(R.string.fuel_log_action)) },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            item(key = "stats") {
                StatRow {
                    StatCard(f.money(state.fuelThisMonthPaisa), stringResource(R.string.fuel_this_month), Modifier.weight(1f))
                    StatCard(
                        state.averageKmpl?.let(f::kmpl) ?: "—",
                        stringResource(R.string.mileage_average),
                        Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.primary,
                        onClick = onOpenMileage,
                    )
                }
            }
            if (!state.loading && state.fuel.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Rounded.LocalGasStation,
                        title = stringResource(R.string.fuel_empty_title),
                        body = stringResource(R.string.fuel_empty_body),
                    )
                }
            } else {
                item(key = "header") { SectionHeader(stringResource(R.string.fuel_history)) }
            }
            items(state.fuel, key = { it.id }) { entry ->
                val date = entry.at.atZone(ZoneId.systemDefault()).toLocalDate()
                RowGroup(Modifier.padding(bottom = 8.dp)) {
                    ListRow(
                        title = "${f.money(entry.totalPaisa)} · ${f.litres(entry.litres)}",
                        value = "${f.bs(date)} · ${f.km(entry.odometerKm)}" + entry.station.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                        icon = if (entry.isFullTank) Icons.Rounded.LocalGasStation else Icons.Rounded.WaterDrop,
                        onClick = { onEdit(entry.id) },
                        trailing = {
                            StatusChip(
                                stringResource(if (entry.isFullTank) R.string.fuel_full else R.string.fuel_partial),
                                if (entry.isFullTank) Tone.GOOD else Tone.NEUTRAL,
                            )
                        },
                    )
                }
            }
            item(key = "space") { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 72.dp)) }
        }
    }
}

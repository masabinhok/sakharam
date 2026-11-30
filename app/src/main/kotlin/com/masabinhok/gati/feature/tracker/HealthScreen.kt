package com.masabinhok.gati.feature.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.parseNumber
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.HealthRing
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SecondaryButton
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Part
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.TextEditSheet
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.plainNumber
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * A ring per part showing how much life is left, based on km AND time since
 * it was last changed. Tap a ring to log a change or edit its interval.
 */
@Composable
fun HealthScreen(
    onBack: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    var selected by rememberSaveable { mutableStateOf<Part?>(null) }
    var editOdo by rememberSaveable { mutableStateOf(false) }

    GatiScaffold(
        title = stringResource(R.string.feature_health),
        subtitle = stringResource(R.string.health_subtitle),
        onBack = onBack,
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "odo") {
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.health_odometer),
                        value = state.currentKm?.let(f::km) ?: stringResource(R.string.health_odometer_unknown),
                        icon = Icons.Rounded.Speed,
                        onClick = { editOdo = true },
                    )
                }
            }
            if (state.parts.all { it.health == null }) {
                item(key = "hint") {
                    GatiCard(color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(stringResource(R.string.health_hint), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            // Rings in rows of two.
            state.parts.chunked(2).forEachIndexed { row, pair ->
                item(key = "row$row") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { status ->
                            GatiCard(Modifier.weight(1f), onClick = { selected = status.part }) {
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    HealthRing(status.health?.remaining, size = 76.dp) {
                                        Icon(status.part.icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(status.part.label(), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                                    Text(
                                        text = status.health?.let { f.digits("${(it.remaining * 100).roundToInt()}%") }
                                            ?: stringResource(R.string.health_unknown),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            item(key = "note") {
                Text(
                    stringResource(R.string.health_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
    }

    selected?.let { part ->
        state.parts.firstOrNull { it.part == part }?.let { status ->
            PartSheet(status, state.currentKm, onDismiss = { selected = null }, viewModel = viewModel)
        }
    }
    if (editOdo) {
        TextEditSheet(
            title = stringResource(R.string.health_odometer),
            initial = state.currentKm?.let(::plainNumber).orEmpty(),
            keyboardType = KeyboardType.Decimal,
            onDismiss = { editOdo = false },
            onSave = { text -> text.parseNumber()?.let(viewModel::recordOdometer); editOdo = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartSheet(status: PartStatus, currentKm: Double?, onDismiss: () -> Unit, viewModel: TrackerViewModel) {
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    var km by remember { mutableStateOf(status.interval.intervalKm?.toString().orEmpty()) }
    var months by remember { mutableStateOf(status.interval.intervalMonths?.toString().orEmpty()) }
    val health = status.health

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HealthRing(health?.remaining, size = 56.dp, stroke = 6.dp) { Icon(status.part.icon, null, Modifier.size(20.dp)) }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(status.part.label(), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = listOfNotNull(
                            health?.kmLeft?.let { if (it >= 0) stringResource(R.string.health_km_left, f.km(it)) else stringResource(R.string.health_km_over, f.km(-it)) },
                            health?.daysLeft?.let { if (it >= 0) stringResource(R.string.health_days_left, f.number(it)) else stringResource(R.string.health_overdue) },
                        ).joinToString(" · ").ifBlank { stringResource(R.string.health_unknown) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                status.lastChange?.let { stringResource(R.string.health_last_changed, f.bs(it.date), f.km(it.odometerKm)) }
                    ?: stringResource(R.string.health_never_changed),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.health_interval), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(km, { km = it.filter(Char::isDigit) }, stringResource(R.string.health_every_km), Modifier.weight(1f))
                NumberField(months, { months = it.filter(Char::isDigit) }, stringResource(R.string.health_every_months), Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(
                    text = stringResource(R.string.health_save_interval),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.confirm()
                        viewModel.setInterval(status.interval.copy(intervalKm = km.toIntOrNull(), intervalMonths = months.toIntOrNull()))
                        onDismiss()
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                text = stringResource(R.string.health_changed_today),
                enabled = currentKm != null,
                onClick = {
                    haptics.confirm()
                    viewModel.markPartChanged(status.part, LocalDate.now(), currentKm ?: 0.0)
                    onDismiss()
                },
            )
            if (currentKm == null) {
                Text(stringResource(R.string.health_need_odometer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

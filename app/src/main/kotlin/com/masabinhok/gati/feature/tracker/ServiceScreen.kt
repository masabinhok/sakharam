package com.masabinhok.gati.feature.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.Money
import com.masabinhok.gati.core.common.parseNumber
import com.masabinhok.gati.core.designsystem.component.EmptyState
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Part
import com.masabinhok.gati.core.model.ServiceRecord
import com.masabinhok.gati.ui.common.DualDatePickerDialog
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.money
import com.masabinhok.gati.ui.common.plainNumber
import java.time.LocalDate

/** All service visits, newest first. Tap a visit to delete it. */
@Composable
fun ServiceScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    var confirmDelete by rememberSaveable { mutableStateOf<Long?>(null) }

    GatiScaffold(
        title = stringResource(R.string.feature_service),
        subtitle = stringResource(R.string.service_subtitle),
        onBack = onBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text(stringResource(R.string.service_add)) },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!state.loading && state.services.isEmpty()) {
                item { EmptyState(Icons.Rounded.Build, stringResource(R.string.service_empty_title), stringResource(R.string.service_empty_body)) }
            }
            items(state.services, key = { it.id }) { s ->
                val parts = s.partsChanged.map { it.label() }
                GatiCard(onClick = { confirmDelete = s.id }) {
                    Text(f.dual(s.date), style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(f.km(s.odometerKm), s.costPaisa.takeIf { it > 0 }?.let { f.money(it) }, s.workshop.ifBlank { null }).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (parts.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(parts.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    if (s.notes.isNotBlank()) Text(s.notes, style = MaterialTheme.typography.bodySmall)
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
    confirmDelete?.let { id ->
        ConfirmDeleteDialog(onDismiss = { confirmDelete = null }, onConfirm = { viewModel.deleteService(id); confirmDelete = null })
    }
}

/** Log a service visit: date, km, cost, workshop and which parts were changed. */
@Composable
fun ServiceAddScreen(
    onBack: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    var dateDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var odo by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf("") }
    var workshop by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var parts by rememberSaveable { mutableStateOf(listOf<String>()) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(dateDay)
    val odoValue = odo.parseNumber()

    LaunchedEffect(state.currentKm) { if (odo.isEmpty()) state.currentKm?.let { odo = plainNumber(it) } }

    GatiScaffold(
        title = stringResource(R.string.service_add),
        subtitle = f.dual(date),
        onBack = onBack,
        bottomBar = {
            BottomActionBar {
            PrimaryButton(
                text = stringResource(R.string.action_save),
                icon = Icons.Rounded.Check,
                enabled = odoValue != null,
                                onClick = {
                    haptics.confirm()
                    viewModel.addService(
                        ServiceRecord(
                            date = date, odometerKm = odoValue ?: 0.0, workshop = workshop.trim(),
                            costPaisa = cost.parseNumber()?.let(Money::paisaOf) ?: 0, notes = notes.trim(),
                            partsChanged = parts.map(Part::valueOf),
                        ),
                    )
                    onBack()
                },
            )
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                RowGroup { ListRow(stringResource(R.string.fuel_date), value = f.dual(date), icon = Icons.Rounded.Event, onClick = { pickDate = true }) }
            }
            item {
                GatiCard {
                    NumberField(odo, { odo = it }, stringResource(R.string.fuel_odometer))
                    Spacer(Modifier.height(12.dp))
                    NumberField(cost, { cost = it }, stringResource(R.string.service_cost))
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(workshop, { workshop = it }, label = { Text(stringResource(R.string.service_workshop)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                }
            }
            item {
                GatiCard {
                    Text(stringResource(R.string.service_parts_changed), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Part.entries.forEach { p ->
                            val on = p.name in parts
                            FilterChip(
                                selected = on,
                                onClick = { haptics.tick(); parts = if (on) parts - p.name else parts + p.name },
                                label = { Text(p.label()) },
                                leadingIcon = { Icon(p.icon, null, Modifier.size(18.dp)) },
                            )
                        }
                    }
                }
            }
            item {
                OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.field_note)) }, minLines = 3, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    if (pickDate) DualDatePickerDialog(initial = date, onDismiss = { pickDate = false }, onPicked = { dateDay = it.toEpochDay(); pickDate = false })
}

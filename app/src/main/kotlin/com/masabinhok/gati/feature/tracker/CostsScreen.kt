package com.masabinhok.gati.feature.tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.masabinhok.gati.core.common.CostCategory
import com.masabinhok.gati.core.common.Money
import com.masabinhok.gati.core.common.parseNumber
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.StackedBar
import com.masabinhok.gati.core.designsystem.component.StackedBarChart
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Expense
import com.masabinhok.gati.core.model.ExpenseCategory
import com.masabinhok.gati.ui.common.DualDatePickerDialog
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.money
import java.time.LocalDate

/** Lifetime cost: totals, cost per km, a monthly chart by category, and your expenses. */
@Composable
fun CostsScreen(
    onBack: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val costs = state.costs
    var editing by rememberSaveable { mutableStateOf<Long?>(null) } // 0 = new
    var confirmDelete by rememberSaveable { mutableStateOf<Long?>(null) }

    GatiScaffold(
        title = stringResource(R.string.feature_costs),
        subtitle = stringResource(R.string.costs_subtitle),
        onBack = onBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = 0L },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text(stringResource(R.string.costs_add)) },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "stats") {
                StatRow {
                    StatCard(f.money(costs?.totalPaisa ?: 0), stringResource(R.string.costs_total), Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                    StatCard(
                        costs?.paisaPerKm?.let { f.money(it.toLong(), withPaisa = true) } ?: "—",
                        stringResource(R.string.costs_per_km),
                        Modifier.weight(1f),
                    )
                }
            }
            if (costs != null && costs.monthly.isNotEmpty()) {
                item(key = "chart") {
                    GatiCard {
                        Text(stringResource(R.string.costs_monthly), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        StackedBarChart(
                            bars = costs.monthly.takeLast(6).map { (month, cats) ->
                                StackedBar(
                                    label = f.monthName(com.masabinhok.gati.core.common.BsDate.fromLocalDate(month.atDay(15)).month).take(4),
                                    segments = CostCategory.entries.mapNotNull { c -> cats[c]?.let { c.color to it.toFloat() } },
                                )
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        // Legend: only categories that have spending.
                        costs.byCategory.entries.sortedByDescending { it.value }.forEach { (cat, paisa) ->
                            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(cat.color))
                                Spacer(Modifier.width(10.dp))
                                Text(cat.label(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(f.money(paisa), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            if (state.expenses.isNotEmpty()) item(key = "header") { SectionHeader(stringResource(R.string.costs_expenses)) }
            items(state.expenses, key = { it.id }) { e ->
                val cat = CostCategory.of(e.category)
                RowGroup {
                    ListRow(
                        title = "${f.money(e.amountPaisa)} · ${e.category.label()}",
                        value = listOf(f.bs(e.date), e.note).filter { it.isNotBlank() }.joinToString(" · "),
                        icon = cat.icon,
                        iconTint = cat.color,
                        // Service costs are edited from the service record.
                        onClick = if (e.serviceId == null) ({ editing = e.id }) else null,
                    )
                }
            }
            item(key = "space") { Spacer(Modifier.height(72.dp)) }
        }
    }

    editing?.let { id ->
        ExpenseSheet(
            existing = state.expenses.firstOrNull { it.id == id },
            onDismiss = { editing = null },
            onSave = { viewModel.saveExpense(it); editing = null },
            onDelete = { confirmDelete = id; editing = null },
        )
    }
    confirmDelete?.let { id ->
        ConfirmDeleteDialog(onDismiss = { confirmDelete = null }, onConfirm = { viewModel.deleteExpense(id); confirmDelete = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseSheet(
    existing: Expense?,
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit,
    onDelete: () -> Unit,
) {
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    var category by remember { mutableStateOf(existing?.category ?: ExpenseCategory.PARKING) }
    var amount by remember { mutableStateOf(existing?.let { com.masabinhok.gati.ui.common.plainNumber(Money.rupees(it.amountPaisa)) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var pickDate by remember { mutableStateOf(false) }
    val value = amount.parseNumber()?.takeIf { it > 0 }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding()) {
            Text(stringResource(if (existing == null) R.string.costs_add else R.string.costs_edit), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseCategory.entries.forEach { c ->
                    FilterChip(
                        selected = c == category,
                        onClick = { haptics.tick(); category = c },
                        label = { Text(c.label()) },
                        leadingIcon = { Icon(CostCategory.of(c).icon, null, Modifier.size(18.dp)) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            NumberField(value = amount, onValueChange = { amount = it }, label = stringResource(R.string.fuel_amount_rs))
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note, onValueChange = { note = it }, label = { Text(stringResource(R.string.field_note)) },
                singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { pickDate = true }) { Text(f.dual(date)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (existing != null) {
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
                    Spacer(Modifier.width(8.dp))
                }
                PrimaryButton(
                    text = stringResource(R.string.action_save),
                    enabled = value != null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.confirm()
                        onSave(
                            Expense(
                                id = existing?.id ?: 0, date = date, category = category,
                                amountPaisa = Money.paisaOf(value ?: 0.0), note = note.trim(),
                            ),
                        )
                    },
                )
            }
        }
    }
    if (pickDate) DualDatePickerDialog(initial = date, onDismiss = { pickDate = false }, onPicked = { date = it; pickDate = false })
}

/** "Delete this?" confirmation used across tracker screens. */
@Composable
fun ConfirmDeleteDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title)) },
        text = { Text(stringResource(R.string.delete_body)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

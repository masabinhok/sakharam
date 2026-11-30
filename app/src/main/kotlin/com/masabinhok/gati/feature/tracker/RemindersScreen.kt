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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.parseNumber
import com.masabinhok.gati.core.data.isDue
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SecondaryButton
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Reminder
import com.masabinhok.gati.core.model.ReminderType
import com.masabinhok.gati.feature.papers.PapersViewModel
import com.masabinhok.gati.feature.papers.label
import com.masabinhok.gati.ui.common.DualDatePickerDialog
import com.masabinhok.gati.ui.common.Expiry
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.label
import com.masabinhok.gati.ui.common.plainNumber
import java.time.LocalDate

/**
 * Your reminders (service, oil, tyre pressure, custom) plus paper renewals,
 * which come straight from the expiry dates in Papers.
 */
@Composable
fun RemindersScreen(
    onBack: () -> Unit,
    onOpenPapers: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
    papersViewModel: PapersViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val papers by papersViewModel.documents.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    var editing by rememberSaveable { mutableStateOf<Long?>(null) } // 0 = new

    GatiScaffold(
        title = stringResource(R.string.feature_reminders),
        subtitle = stringResource(R.string.reminders_subtitle),
        onBack = onBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = 0L },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text(stringResource(R.string.reminders_add)) },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.reminders, key = { it.id }) { r ->
                val due = r.isDue(state.currentKm)
                RowGroup {
                    ListRow(
                        title = r.label(),
                        value = describe(r, f),
                        icon = if (r.enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        iconTint = if (due) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        onClick = { editing = r.id },
                        trailing = if (due) ({ StatusChip(stringResource(R.string.reminders_due), Tone.BAD) }) else null,
                    )
                }
            }
            item(key = "papers") { SectionHeader(stringResource(R.string.reminders_papers)) }
            item(key = "papersList") {
                RowGroup {
                    papers.orEmpty().forEach { d ->
                        val expiry = Expiry.of(d.document.expiresOn)
                        ListRow(
                            title = d.document.type.label(),
                            value = d.document.expiresOn?.let(f::dual) ?: stringResource(R.string.expiry_unknown),
                            icon = Icons.Rounded.Description,
                            onClick = onOpenPapers,
                            trailing = { StatusChip(expiry.label(), expiry.tone) },
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    editing?.let { id ->
        ReminderSheet(
            existing = state.reminders.firstOrNull { it.id == id },
            onDismiss = { editing = null },
            viewModel = viewModel,
        )
    }
}

@Composable
private fun describe(r: Reminder, f: com.masabinhok.gati.core.common.DateFormatter): String = listOfNotNull(
    r.dueDate?.let(f::bs),
    r.dueKm?.let(f::km),
    r.repeatDays?.let { stringResource(R.string.reminders_every_days, f.number(it)) },
    r.repeatKm?.let { stringResource(R.string.reminders_every_km, f.km(it.toDouble())) },
).joinToString(" · ")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderSheet(existing: Reminder?, onDismiss: () -> Unit, viewModel: TrackerViewModel) {
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    val base = existing ?: Reminder(type = ReminderType.CUSTOM, dueDate = LocalDate.now().plusDays(7))
    var title by remember { mutableStateOf(base.title) }
    var dueDate by remember { mutableStateOf(base.dueDate) }
    var dueKm by remember { mutableStateOf(base.dueKm?.let(::plainNumber).orEmpty()) }
    var repeatDays by remember { mutableStateOf(base.repeatDays?.toString().orEmpty()) }
    var repeatKm by remember { mutableStateOf(base.repeatKm?.toString().orEmpty()) }
    var enabled by remember { mutableStateOf(base.enabled) }
    var pickDate by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(base.label(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { enabled = it; haptics.toggle(it) })
            }
            if (base.type == ReminderType.CUSTOM) {
                OutlinedTextField(title, { title = it }, label = { Text(stringResource(R.string.reminders_title)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            }
            TextButton(onClick = { pickDate = true }) {
                Text(dueDate?.let { stringResource(R.string.reminders_due_on, f.dual(it)) } ?: stringResource(R.string.reminders_set_date))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(dueKm, { dueKm = it }, stringResource(R.string.reminders_due_km), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(repeatDays, { repeatDays = it.filter(Char::isDigit) }, stringResource(R.string.reminders_repeat_days), Modifier.weight(1f))
                NumberField(repeatKm, { repeatKm = it.filter(Char::isDigit) }, stringResource(R.string.reminders_repeat_km), Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            if (existing != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton(stringResource(R.string.reminders_done), onClick = { haptics.confirm(); viewModel.markReminderDone(existing); onDismiss() }, modifier = Modifier.weight(1f))
                    if (existing.type == ReminderType.CUSTOM) {
                        TextButton(onClick = { viewModel.deleteReminder(existing.id); onDismiss() }) {
                            Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(Modifier.width(8.dp).height(8.dp))
            }
            PrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    haptics.confirm()
                    viewModel.saveReminder(
                        base.copy(
                            title = title.trim(), dueDate = dueDate, dueKm = dueKm.parseNumber(),
                            repeatDays = repeatDays.toIntOrNull(), repeatKm = repeatKm.toIntOrNull(),
                            enabled = enabled, lastNotifiedOn = null,
                        ),
                    )
                    onDismiss()
                },
            )
        }
    }
    if (pickDate) DualDatePickerDialog(initial = dueDate, onDismiss = { pickDate = false }, onPicked = { dueDate = it; pickDate = false }, onClear = { dueDate = null; pickDate = false })
}

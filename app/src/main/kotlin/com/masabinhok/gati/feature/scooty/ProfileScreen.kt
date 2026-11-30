package com.masabinhok.gati.feature.scooty

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Vehicle
import com.masabinhok.gati.ui.common.DualDatePickerDialog
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.TextEditSheet
import com.masabinhok.gati.ui.common.rememberOpenEditor

/** Fields on the profile that are edited with a text sheet. */
private enum class TextField { NICKNAME, MODEL, COLOUR, PLATE, CHASSIS, ENGINE }

/** View and edit the scooter's details. Tap any row to change it. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenGallery: () -> Unit,
    viewModel: ScootyViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val vehicle = state.vehicle
    val formatter = LocalDateFormatter.current
    var editor by rememberOpenEditor()
    val haptics = rememberHaptics()
    val notSet = stringResource(R.string.value_not_set)

    GatiScaffold(
        title = stringResource(R.string.profile_title),
        subtitle = vehicle?.nickname,
        onBack = onBack,
        actions = {
            IconButton(onClick = onOpenGallery) { Icon(Icons.Rounded.Edit, stringResource(R.string.profile_change_cover)) }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding)) {
            item(key = "cover") {
                GatiCard(onClick = onOpenGallery, contentPadding = PaddingValues(0.dp)) {
                    CoverPhotoCard(
                        cover = state.cover,
                        title = vehicle?.nickname.orEmpty(),
                        subtitle = stringResource(R.string.profile_change_cover),
                    )
                }
            }
            if (vehicle == null) return@LazyColumn

            item(key = "identity") {
                SectionHeader(stringResource(R.string.profile_section_identity))
                RowGroup {
                    ListRow(stringResource(R.string.field_nickname), value = vehicle.nickname, icon = Icons.Rounded.TwoWheeler, onClick = { editor = TextField.NICKNAME.name })
                    RowDivider()
                    ListRow(stringResource(R.string.field_model), value = vehicle.model, icon = Icons.Rounded.Settings, onClick = { editor = TextField.MODEL.name })
                    RowDivider()
                    ListRow(stringResource(R.string.field_colour), value = vehicle.colour, icon = Icons.Rounded.Palette, onClick = { editor = TextField.COLOUR.name })
                    RowDivider()
                    ListRow(
                        stringResource(R.string.field_purchase_date),
                        value = vehicle.purchaseDate?.let(formatter::dual) ?: notSet,
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = { editor = EDITOR_DATE },
                    )
                }
            }
            item(key = "numbers") {
                SectionHeader(stringResource(R.string.profile_section_numbers))
                RowGroup {
                    ListRow(stringResource(R.string.field_plate), value = vehicle.plate.ifBlank { notSet }, icon = Icons.Rounded.Pin, onClick = { editor = TextField.PLATE.name })
                    RowDivider()
                    ListRow(stringResource(R.string.field_chassis), value = vehicle.chassisNumber.ifBlank { notSet }, icon = Icons.Rounded.Tag, onClick = { editor = TextField.CHASSIS.name })
                    RowDivider()
                    ListRow(stringResource(R.string.field_engine), value = vehicle.engineNumber.ifBlank { notSet }, icon = Icons.Rounded.Memory, onClick = { editor = TextField.ENGINE.name })
                }
            }
        }
    }

    // ── Editors ──
    val current = vehicle ?: return
    val close = { editor = null }
    when (editor) {
        EDITOR_DATE -> DualDatePickerDialog(
            initial = current.purchaseDate,
            onDismiss = close,
            onPicked = { date -> haptics.confirm(); viewModel.update { it.copy(purchaseDate = date) }; close() },
            onClear = { viewModel.update { it.copy(purchaseDate = null) }; close() },
        )
        null -> Unit
        else -> {
            val field = TextField.valueOf(editor!!)
            TextEditSheet(
                title = stringResource(field.label()),
                initial = field.read(current),
                capitalization = if (field.isCode()) KeyboardCapitalization.Characters else KeyboardCapitalization.Words,
                onDismiss = close,
                onSave = { text -> viewModel.update { field.write(it, text) }; close() },
            )
        }
    }
}

private const val EDITOR_DATE = "DATE"

private fun TextField.isCode() = this == TextField.PLATE || this == TextField.CHASSIS || this == TextField.ENGINE

private fun TextField.label(): Int = when (this) {
    TextField.NICKNAME -> R.string.field_nickname
    TextField.MODEL -> R.string.field_model
    TextField.COLOUR -> R.string.field_colour
    TextField.PLATE -> R.string.field_plate
    TextField.CHASSIS -> R.string.field_chassis
    TextField.ENGINE -> R.string.field_engine
}

private fun TextField.read(v: Vehicle): String = when (this) {
    TextField.NICKNAME -> v.nickname
    TextField.MODEL -> v.model
    TextField.COLOUR -> v.colour
    TextField.PLATE -> v.plate
    TextField.CHASSIS -> v.chassisNumber
    TextField.ENGINE -> v.engineNumber
}

private fun TextField.write(v: Vehicle, text: String): Vehicle = when (this) {
    // A nickname can't be empty; keep the old one if the field was cleared.
    TextField.NICKNAME -> v.copy(nickname = text.ifBlank { v.nickname })
    TextField.MODEL -> v.copy(model = text.ifBlank { v.model })
    TextField.COLOUR -> v.copy(colour = text)
    TextField.PLATE -> v.copy(plate = text)
    TextField.CHASSIS -> v.copy(chassisNumber = text)
    TextField.ENGINE -> v.copy(engineNumber = text)
}

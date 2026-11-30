package com.masabinhok.gati.feature.papers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.ui.common.DualDatePickerDialog
import com.masabinhok.gati.ui.common.Expiry
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.PhotoImage
import com.masabinhok.gati.ui.common.PhotoSourceSheet
import com.masabinhok.gati.ui.common.TextEditSheet
import com.masabinhok.gati.ui.common.label
import com.masabinhok.gati.ui.common.rememberOpenEditor
import com.masabinhok.gati.ui.common.rememberPhotoSource

private const val EDIT_NUMBER = "number"
private const val EDIT_ISSUED = "issued"
private const val EDIT_EXPIRES = "expires"
private const val EDIT_NOTE = "note"

/** One paper: photos (front, back...), number, dates and a note. */
@Composable
fun PaperDetailScreen(
    onBack: () -> Unit,
    onOpenPhoto: (owner: String, ownerId: Long, photoId: Long) -> Unit,
    viewModel: PaperDetailViewModel = hiltViewModel(),
) {
    val data by viewModel.document.collectAsStateWithLifecycle()
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val formatter = LocalDateFormatter.current
    val haptics = rememberHaptics()
    val source = rememberPhotoSource { viewModel.addPhotos(it) }
    var editor by rememberOpenEditor()
    val notSet = stringResource(R.string.value_not_set)
    val type = viewModel.type

    GatiScaffold(
        title = type.label(),
        subtitle = type.hint(),
        onBack = onBack,
    ) { padding ->
        val doc = data?.document
        LazyColumn(contentPadding = rememberListPadding(padding)) {
            item(key = "photos") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(data?.photos.orEmpty(), key = { it.id }) { photo ->
                        PhotoImage(
                            path = photo.thumbnailPath,
                            contentDescription = null,
                            modifier = Modifier
                                .height(150.dp)
                                .width(210.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onOpenPhoto(PhotoOwner.DOCUMENT.name, photo.ownerId, photo.id) },
                        )
                    }
                    item(key = "add") { AddPhotoTile(onClick = { source.showChooser = true }) }
                }
                if (importing) LinearProgressIndicator(Modifier.padding(top = 8.dp))
            }

            if (doc == null) return@LazyColumn
            item(key = "details") {
                val expiry = Expiry.of(doc.expiresOn)
                SectionHeader(stringResource(R.string.papers_section_details))
                RowGroup {
                    ListRow(stringResource(R.string.field_doc_number), value = doc.number.ifBlank { notSet }, icon = Icons.Rounded.Tag, onClick = { editor = EDIT_NUMBER })
                    RowDivider()
                    ListRow(stringResource(R.string.field_issued_on), value = doc.issuedOn?.let(formatter::dual) ?: notSet, icon = Icons.Rounded.Event, onClick = { editor = EDIT_ISSUED })
                    RowDivider()
                    ListRow(
                        stringResource(R.string.field_expires_on),
                        value = doc.expiresOn?.let(formatter::dual) ?: notSet,
                        icon = Icons.Rounded.EventBusy,
                        iconTint = if (expiry.tone == Tone.BAD) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        onClick = { editor = EDIT_EXPIRES },
                        trailing = if (expiry != Expiry.Unknown) ({ StatusChip(expiry.label(), expiry.tone) }) else null,
                    )
                    RowDivider()
                    ListRow(stringResource(R.string.field_note), value = doc.note.ifBlank { notSet }, icon = Icons.AutoMirrored.Rounded.Notes, onClick = { editor = EDIT_NOTE })
                }
            }
            item(key = "disclaimer") {
                Spacer(Modifier.height(16.dp))
                DisclaimerCard()
            }
        }
    }

    PhotoSourceSheet(source)

    val doc = data?.document ?: return
    val close = { editor = null }
    when (editor) {
        EDIT_NUMBER -> TextEditSheet(
            title = stringResource(R.string.field_doc_number),
            initial = doc.number,
            capitalization = KeyboardCapitalization.Characters,
            onDismiss = close,
            onSave = { text -> viewModel.update { it.copy(number = text) }; close() },
        )
        EDIT_NOTE -> TextEditSheet(
            title = stringResource(R.string.field_note),
            initial = doc.note,
            singleLine = false,
            onDismiss = close,
            onSave = { text -> viewModel.update { it.copy(note = text) }; close() },
        )
        EDIT_ISSUED -> DualDatePickerDialog(
            initial = doc.issuedOn,
            onDismiss = close,
            onPicked = { date -> haptics.confirm(); viewModel.update { it.copy(issuedOn = date) }; close() },
            onClear = { viewModel.update { it.copy(issuedOn = null) }; close() },
        )
        EDIT_EXPIRES -> DualDatePickerDialog(
            initial = doc.expiresOn,
            onDismiss = close,
            onPicked = { date -> haptics.confirm(); viewModel.update { it.copy(expiresOn = date) }; close() },
            onClear = { viewModel.update { it.copy(expiresOn = null) }; close() },
        )
    }
}

@Composable
private fun AddPhotoTile(onClick: () -> Unit) {
    Box(
        Modifier
            .height(150.dp)
            .width(120.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.action_add_photo), style = MaterialTheme.typography.labelLarge)
        }
    }
}


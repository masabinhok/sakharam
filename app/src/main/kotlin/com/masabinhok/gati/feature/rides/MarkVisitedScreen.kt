package com.masabinhok.gati.feature.rides

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Memory
import com.masabinhok.gati.ui.common.DualDatePickerDialog
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.PhotoSourceSheet
import com.masabinhok.gati.ui.common.rememberPhotoSource
import java.time.LocalDate

/** "Mark visited": save a memory of the ride with photos, a rating and a few words. */
@Composable
fun MarkVisitedScreen(
    placeId: Long,
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: RidesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val place = state.places.firstOrNull { it.place.id == placeId }?.place
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    var day by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var rating by rememberSaveable { mutableIntStateOf(0) }
    var text by rememberSaveable { mutableStateOf("") }
    // Picked photos are kept as URI strings so they survive rotation.
    var photos by rememberSaveable { mutableStateOf(listOf<String>()) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }
    val source = rememberPhotoSource { uris -> photos = photos + uris.map(Uri::toString) }

    GatiScaffold(
        title = stringResource(R.string.place_mark_visited),
        subtitle = place?.name,
        onBack = onBack,
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    text = stringResource(R.string.action_save),
                    icon = Icons.Rounded.Check,
                    enabled = !saving,
                    onClick = {
                        haptics.confirm()
                        saving = true
                        viewModel.saveMemory(
                            Memory(placeId = placeId, date = LocalDate.ofEpochDay(day), text = text.trim(), rating = rating),
                            photos.map(String::toUri),
                            onDone,
                        )
                    },
                )
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                RowGroup { ListRow(stringResource(R.string.fuel_date), value = f.dual(LocalDate.ofEpochDay(day)), icon = Icons.Rounded.Event, onClick = { pickDate = true }) }
            }
            item {
                GatiCard {
                    Text(stringResource(R.string.memory_rating), style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { haptics.tick(); rating = star }, modifier = Modifier.size(56.dp)) {
                                Icon(
                                    Icons.Rounded.Star, stringResource(R.string.memory_stars, star),
                                    tint = if (star <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    text, { text = it }, label = { Text(stringResource(R.string.memory_text)) },
                    placeholder = { Text(stringResource(R.string.memory_text_hint)) },
                    minLines = 4, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(photos, key = { it }) { uri ->
                        AsyncImage(model = uri, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.size(120.dp).clip(MaterialTheme.shapes.medium))
                    }
                    item(key = "add") {
                        Box(
                            Modifier.size(120.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).clickable { source.showChooser = true },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.AddAPhoto, stringResource(R.string.action_add_photos), tint = MaterialTheme.colorScheme.primary) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.memory_track_later), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    PhotoSourceSheet(source)
    if (pickDate) DualDatePickerDialog(initial = LocalDate.ofEpochDay(day), onDismiss = { pickDate = false }, onPicked = { day = it.toEpochDay(); pickDate = false })
}

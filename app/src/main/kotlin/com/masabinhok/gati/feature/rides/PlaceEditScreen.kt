package com.masabinhok.gati.feature.rides

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.Geo
import com.masabinhok.gati.core.common.parseNumber
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Difficulty
import com.masabinhok.gati.core.model.Place
import com.masabinhok.gati.feature.tracker.ConfirmDeleteDialog
import com.masabinhok.gati.feature.tracker.NumberField
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.PhotoSourceSheet
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.plainNumber
import com.masabinhok.gati.ui.common.rememberPhotoSource
import java.util.Locale
import kotlin.math.roundToInt

/** Add or edit a bucket-list place. Paste a Google Maps link to drop the pin. */
@Composable
fun PlaceEditScreen(
    placeId: Long,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: RidesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val existing = state.places.firstOrNull { it.place.id == placeId }?.place
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    var loaded by rememberSaveable { mutableStateOf(placeId == 0L) }
    var name by rememberSaveable { mutableStateOf("") }
    var difficulty by rememberSaveable { mutableStateOf(Difficulty.EASY) }
    var locationText by rememberSaveable { mutableStateOf("") }
    var distance by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var guide by rememberSaveable { mutableStateOf("") }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val photoSource = rememberPhotoSource(multiple = false) { uris -> if (placeId != 0L) viewModel.addCoverPhoto(placeId, uris) }

    // Fill the form once the existing place has loaded.
    LaunchedEffect(existing) {
        if (!loaded && existing != null) {
            name = existing.name
            difficulty = existing.difficulty
            locationText = existing.location?.let { String.format(Locale.US, "%.6f, %.6f", it.lat, it.lng) }.orEmpty()
            distance = existing.distanceKm?.let(::plainNumber).orEmpty()
            notes = existing.notes
            guide = existing.guide
            loaded = true
        }
    }
    val location = Geo.parseCoordinate(locationText)
    // Without a typed distance, estimate from the pin (straight line × 1.3 for road bends).
    val estimatedKm = location?.let { Geo.distanceM(Geo.KATHMANDU, it) / 1000 * 1.3 }

    GatiScaffold(
        title = stringResource(if (placeId == 0L) R.string.place_add else R.string.place_edit),
        onBack = onBack,
        actions = {
            if (placeId != 0L) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, stringResource(R.string.action_delete)) }
        },
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    text = stringResource(R.string.action_save),
                    icon = Icons.Rounded.Check,
                    enabled = name.isNotBlank(),
                    onClick = {
                        haptics.confirm()
                        val base = existing ?: Place(name = name)
                        viewModel.save(
                            base.copy(
                                name = name.trim(), difficulty = difficulty, location = location,
                                distanceKm = distance.parseNumber() ?: estimatedKm?.let { (it * 10).roundToInt() / 10.0 },
                                notes = notes.trim(), guide = guide.trim(),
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
                GatiCard {
                    OutlinedTextField(
                        name, { name = it }, label = { Text(stringResource(R.string.place_name)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.place_difficulty), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Difficulty.entries.forEach { d ->
                            FilterChip(selected = d == difficulty, onClick = { haptics.tick(); difficulty = d }, label = { Text(d.label()) })
                        }
                    }
                }
            }
            item {
                GatiCard {
                    OutlinedTextField(
                        locationText, { locationText = it },
                        label = { Text(stringResource(R.string.place_location)) },
                        placeholder = { Text(stringResource(R.string.place_location_hint)) },
                        supportingText = {
                            Text(
                                when {
                                    locationText.isBlank() -> stringResource(R.string.place_location_help)
                                    location == null -> stringResource(R.string.place_location_bad)
                                    else -> stringResource(R.string.place_location_ok, f.km(Geo.distanceM(Geo.KATHMANDU, location) / 1000))
                                },
                            )
                        },
                        isError = locationText.isNotBlank() && location == null,
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    NumberField(
                        distance, { distance = it }, stringResource(R.string.place_distance),
                        supporting = estimatedKm?.takeIf { distance.isBlank() }?.let { stringResource(R.string.place_distance_estimate, f.km(it)) },
                    )
                }
            }
            item {
                GatiCard {
                    OutlinedTextField(guide, { guide = it }, label = { Text(stringResource(R.string.place_guide)) }, placeholder = { Text(stringResource(R.string.place_guide_hint)) }, minLines = 3, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.field_note)) }, minLines = 2, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                }
            }
            if (placeId != 0L) {
                item {
                    RowGroup {
                        ListRow(stringResource(R.string.place_cover), icon = Icons.Rounded.AddAPhoto, onClick = { photoSource.showChooser = true })
                    }
                }
            }
        }
    }
    PhotoSourceSheet(photoSource)
    if (confirmDelete) {
        ConfirmDeleteDialog(onDismiss = { confirmDelete = false }, onConfirm = { viewModel.delete(placeId); confirmDelete = false; onDeleted() })
    }
}

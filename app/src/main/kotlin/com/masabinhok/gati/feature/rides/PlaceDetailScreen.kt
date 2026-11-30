package com.masabinhok.gati.feature.rides

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.PhotoImage
import com.masabinhok.gati.ui.common.TextEditSheet
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.navigation.sharedElement
import java.util.Locale

/** One bucket-list place: photo, facts, guide, packing checklist and memories. */
@Composable
fun PlaceDetailScreen(
    placeId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onMarkVisited: () -> Unit,
    onOpenPhoto: (String, Long, Long) -> Unit,
    viewModel: RidesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val packingFlow = remember(placeId) { viewModel.packing(placeId) }
    val packing by packingFlow.collectAsStateWithLifecycle(emptyList())
    val card = state.places.firstOrNull { it.place.id == placeId }
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    val context = LocalContext.current
    var addItem by rememberSaveable { mutableStateOf(false) }

    if (card == null) {
        if (!state.loading) androidx.compose.runtime.LaunchedEffect(Unit) { onBack() } // deleted
        return
    }
    val p = card.place

    GatiScaffold(
        title = p.name,
        subtitle = p.difficulty.label(),
        onBack = onBack,
        actions = { IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, stringResource(R.string.place_edit)) } },
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    text = stringResource(if (p.visited) R.string.place_add_memory else R.string.place_mark_visited),
                    icon = Icons.Rounded.Flag,
                    onClick = onMarkVisited,
                )
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "cover") {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
                    PhotoImage(
                        card.cover?.path, p.name,
                        Modifier.fillMaxSize().sharedElement("place-${p.id}").clip(MaterialTheme.shapes.large),
                        placeholderIcon = Icons.Rounded.Explore,
                    )
                }
            }
            item(key = "chips") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip(p.difficulty.label(), p.difficulty.tone)
                    p.distanceKm?.let { StatusChip(f.km(it), Tone.NEUTRAL) }
                    if (p.visited) StatusChip(stringResource(R.string.place_visited), Tone.GOOD)
                }
            }
            item(key = "facts") {
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.place_location),
                        value = p.location?.let { String.format(Locale.US, "%.5f, %.5f", it.lat, it.lng) } ?: stringResource(R.string.place_no_location),
                        icon = Icons.Rounded.Place,
                        onClick = p.location?.let { loc ->
                            {
                                // Opens any maps app the phone has (Google Maps, OsmAnd...).
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, "geo:${loc.lat},${loc.lng}?q=${loc.lat},${loc.lng}(${android.net.Uri.encode(p.name)})".toUri()))
                                }
                            }
                        } ?: onEdit,
                    )
                    if (p.guide.isNotBlank()) {
                        RowDivider()
                        ListRow(stringResource(R.string.place_guide), value = p.guide, icon = Icons.Rounded.Route)
                    }
                    if (p.notes.isNotBlank()) {
                        RowDivider()
                        ListRow(stringResource(R.string.field_note), value = p.notes, icon = Icons.AutoMirrored.Rounded.Notes)
                    }
                }
            }

            item(key = "packingHeader") {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    SectionHeader(
                        stringResource(R.string.place_packing, f.number(packing.count { it.checked }), f.number(packing.size)),
                        Modifier.weight(1f),
                    )
                    IconButton(onClick = { haptics.tick(); viewModel.resetPacking(p.id) }) { Icon(Icons.Rounded.Refresh, stringResource(R.string.place_packing_reset)) }
                    IconButton(onClick = { addItem = true }) { Icon(Icons.Rounded.Add, stringResource(R.string.place_packing_add)) }
                }
            }
            item(key = "packing") {
                RowGroup {
                    packing.forEachIndexed { i, item ->
                        if (i > 0) RowDivider()
                        ListRow(
                            title = item.text,
                            icon = if (item.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            iconTint = if (item.checked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { haptics.toggle(!item.checked); viewModel.togglePacking(item) },
                            trailing = {
                                IconButton(onClick = { viewModel.deletePacking(item.id) }) {
                                    Icon(Icons.Rounded.Close, stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.outline)
                                }
                            },
                        )
                    }
                }
            }

            if (card.memories.isNotEmpty()) {
                item(key = "memHeader") { SectionHeader(stringResource(R.string.rides_tab_memories)) }
                items(state.memories.filter { it.memory.placeId == p.id }, key = { "m${it.memory.id}" }) { m ->
                    MemoryCardView(m, onOpenPhoto)
                }
            }
            item(key = "end") { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (addItem) {
        TextEditSheet(
            title = stringResource(R.string.place_packing_add),
            initial = "",
            onDismiss = { addItem = false },
            onSave = { text -> if (text.isNotBlank()) viewModel.addPacking(p.id, text); addItem = false },
        )
    }
}

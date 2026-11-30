package com.masabinhok.gati.feature.rides

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.EmptyState
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.PhotoImage
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.navigation.sharedElement

/** The Rides tab: your bucket list and your ride memories. */
@Composable
fun RidesScreen(
    onOpenPlace: (Long) -> Unit,
    onAddPlace: () -> Unit,
    onOpenPhoto: (owner: String, ownerId: Long, photoId: Long) -> Unit,
    onOpenMap: () -> Unit = {},
    extraTabs: List<Pair<Int, @Composable (PaddingValues) -> Unit>> = emptyList(),
    viewModel: RidesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(R.string.rides_tab_bucket, R.string.rides_tab_memories) + extraTabs.map { it.first }

    GatiScaffold(
        title = stringResource(R.string.tab_rides),
        subtitle = stringResource(R.string.rides_progress, f.number(state.visitedCount), f.number(state.places.size)),
        actions = {
            androidx.compose.material3.IconButton(onClick = onOpenMap) {
                Icon(Icons.Rounded.Map, stringResource(R.string.memories_map))
            }
        },
        floatingActionButton = {
            if (tab == 0) {
                ExtendedFloatingActionButton(
                    onClick = onAddPlace,
                    icon = { Icon(Icons.Rounded.Add, null) },
                    text = { Text(stringResource(R.string.place_add)) },
                )
            }
        },
    ) { padding ->
        Column {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = padding.calculateTopPadding()).padding(horizontal = 16.dp, vertical = 4.dp)) {
                tabs.forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = tab == i,
                        onClick = { haptics.tick(); tab = i },
                        shape = SegmentedButtonDefaults.itemShape(i, tabs.size),
                    ) { Text(stringResource(label), maxLines = 1) }
                }
            }
            val listPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = padding.calculateBottomPadding() + 96.dp)
            when (tab) {
                0 -> BucketList(state, listPadding, onOpenPlace)
                1 -> MemoriesList(state, listPadding, onOpenPhoto, onOpenPlace)
                else -> extraTabs[tab - 2].second(listPadding)
            }
        }
    }
}

@Composable
private fun BucketList(state: RidesState, padding: PaddingValues, onOpenPlace: (Long) -> Unit) {
    val f = LocalDateFormatter.current
    LazyColumn(contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.places.isNotEmpty()) {
            item(key = "progress") {
                LinearProgressIndicator(
                    progress = { state.visitedCount / state.places.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.small),
                )
            }
        }
        if (!state.loading && state.places.isEmpty()) {
            item { EmptyState(Icons.Rounded.Explore, stringResource(R.string.places_empty_title), stringResource(R.string.places_empty_body)) }
        }
        items(state.places, key = { it.place.id }) { card ->
            val p = card.place
            GatiCard(onClick = { onOpenPlace(p.id) }, contentPadding = PaddingValues(0.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(2.2f)) {
                    PhotoImage(
                        card.cover?.path, null,
                        Modifier.fillMaxSize().sharedElement("place-${p.id}").clip(MaterialTheme.shapes.large),
                        placeholderIcon = Icons.Rounded.Explore,
                    )
                    if (p.visited) {
                        Icon(
                            Icons.Rounded.CheckCircle, stringResource(R.string.place_visited),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(28.dp),
                        )
                    }
                }
                Column(Modifier.padding(16.dp)) {
                    Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(p.difficulty.label(), p.difficulty.tone)
                        p.distanceKm?.let { StatusChip(f.km(it), Tone.NEUTRAL) }
                        if (card.memories.isNotEmpty()) StatusChip(pluralStringResource(R.plurals.place_memories_n, card.memories.size, f.number(card.memories.size)), Tone.NEUTRAL)
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoriesList(
    state: RidesState,
    padding: PaddingValues,
    onOpenPhoto: (String, Long, Long) -> Unit,
    onOpenPlace: (Long) -> Unit,
) {
    val f = LocalDateFormatter.current
    LazyColumn(contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!state.loading && state.memories.isEmpty()) {
            item { EmptyState(Icons.Rounded.PhotoAlbum, stringResource(R.string.memories_empty_title), stringResource(R.string.memories_empty_body)) }
        }
        items(state.memories, key = { it.memory.id }) { card ->
            MemoryCardView(card, onOpenPhoto, onClickPlace = card.place?.let { p -> { onOpenPlace(p.id) } })
        }
    }
}

/** One memory: photos, place, date, stars and your words. */
@Composable
fun MemoryCardView(card: MemoryCard, onOpenPhoto: (String, Long, Long) -> Unit, onClickPlace: (() -> Unit)? = null) {
    val f = LocalDateFormatter.current
    GatiCard(onClick = onClickPlace, contentPadding = PaddingValues(0.dp)) {
        if (card.photos.isNotEmpty()) {
            LazyRow(contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(card.photos, key = { it.id }) { photo ->
                    PhotoImage(
                        photo.thumbnailPath, null,
                        Modifier.size(140.dp).clip(MaterialTheme.shapes.medium)
                            .clickable { onOpenPhoto(PhotoOwner.MEMORY.name, photo.ownerId, photo.id) },
                    )
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp, top = if (card.photos.isEmpty()) 16.dp else 0.dp)) {
            Text(card.place?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(f.dual(card.memory.date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Stars(card.memory.rating, 14)
            }
            if (card.memory.text.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(card.memory.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Read-only star rating. */
@Composable
fun Stars(rating: Int, sizeDp: Int = 18) {
    Row {
        repeat(5) { i ->
            Icon(
                Icons.Rounded.Star, null,
                tint = if (i < rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(sizeDp.dp),
            )
        }
    }
}

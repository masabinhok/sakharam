package com.masabinhok.gati.feature.scooty

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.masabinhok.gati.core.designsystem.component.EmptyState
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.ui.common.PhotoImage
import com.masabinhok.gati.ui.common.PhotoSourceSheet
import com.masabinhok.gati.ui.common.rememberPhotoSource

/**
 * All photos of the scooter. Tap to view, long-press to set as cover or delete.
 * The "Add" button sits bottom-right, within thumb reach.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    onBack: () -> Unit,
    onOpenPhoto: (owner: String, ownerId: Long, photoId: Long) -> Unit,
    viewModel: ScootyViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val source = rememberPhotoSource { viewModel.addPhotos(it) }
    var menuFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    val coverId = state.cover?.id

    GatiScaffold(
        title = stringResource(R.string.gallery_title),
        subtitle = state.vehicle?.nickname,
        onBack = onBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { source.showChooser = true },
                icon = { Icon(Icons.Rounded.AddAPhoto, null) },
                text = { Text(stringResource(R.string.action_add_photos)) },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        Column {
            if (importing) LinearProgressIndicator(Modifier.padding(top = padding.calculateTopPadding()).padding(horizontal = 16.dp))
            if (!state.loading && state.photos.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.AddAPhoto,
                    title = stringResource(R.string.gallery_empty_title),
                    body = stringResource(R.string.gallery_empty_body),
                    modifier = Modifier.padding(padding),
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(
                    start = 12.dp, end = 12.dp,
                    top = if (importing) 8.dp else padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp, // room for the button
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.photos, key = { it.id }) { photo ->
                    Box(
                        Modifier
                            .padding(4.dp)
                            .aspectRatio(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .combinedClickable(
                                onClick = { onOpenPhoto(PhotoOwner.VEHICLE.name, photo.ownerId, photo.id) },
                                onLongClick = { haptics.longPress(); menuFor = photo.id },
                            ),
                    ) {
                        PhotoImage(photo.thumbnailPath, contentDescription = null, modifier = Modifier.fillMaxSize())
                        if (photo.id == coverId) CoverBadge(Modifier.align(Alignment.TopEnd))
                    }
                }
            }
        }
    }

    PhotoSourceSheet(source)

    // Long-press menu
    val menuPhoto = state.photos.firstOrNull { it.id == menuFor }
    if (menuPhoto != null) {
        ModalBottomSheet(onDismissRequest = { menuFor = null }) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.gallery_set_cover),
                        icon = Icons.Rounded.Star,
                        trailing = null,
                        onClick = { haptics.confirm(); viewModel.setCover(menuPhoto); menuFor = null },
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.action_delete),
                        icon = Icons.Rounded.Delete,
                        iconTint = MaterialTheme.colorScheme.error,
                        trailing = null,
                        onClick = { confirmDelete = menuPhoto.id; menuFor = null },
                    )
                }
            }
        }
    }

    val deletePhoto: Photo? = state.photos.firstOrNull { it.id == confirmDelete }
    if (deletePhoto != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(stringResource(R.string.gallery_delete_title)) },
            text = { Text(stringResource(R.string.gallery_delete_body)) },
            confirmButton = {
                TextButton(onClick = { haptics.confirm(); viewModel.deletePhoto(deletePhoto); confirmDelete = null }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun CoverBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .padding(6.dp)
            .size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Star,
            contentDescription = stringResource(R.string.gallery_cover),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(16.dp),
        )
    }
}

package com.masabinhok.gati.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import java.io.File

/**
 * Shows a photo stored by Gati (a file path, or a built-in
 * `file:///android_asset/...` image). If [path] is null, shows a placeholder icon.
 *
 * Images are decoded at the size they are displayed, never larger, which keeps
 * memory use and scroll jank low.
 */
@Composable
fun PhotoImage(
    path: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderIcon: ImageVector = Icons.Rounded.TwoWheeler,
    /** Software bitmaps are needed when we capture the image to share it. */
    allowHardware: Boolean = true,
) {
    if (path == null) {
        Box(
            modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                placeholderIcon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxSize(0.4f),
            )
        }
        return
    }
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(photoModel(path))
            .allowHardware(allowHardware)
            .build(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

/** Asset URIs are passed as strings; real files as [File] objects. */
fun photoModel(path: String): Any = if (path.startsWith("file:///android_asset/")) path else File(path)

/** Placeholder-free variant used in full-screen viewers. */
@Composable
fun FullPhoto(path: String, contentDescription: String?, modifier: Modifier = Modifier) {
    AsyncImage(
        model = photoModel(path),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.fillMaxWidth(),
    )
}

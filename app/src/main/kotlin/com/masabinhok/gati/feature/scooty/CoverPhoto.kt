package com.masabinhok.gati.feature.scooty

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.ui.common.PhotoImage
import com.masabinhok.gati.ui.navigation.SharedKeys
import com.masabinhok.gati.ui.navigation.sharedElement

/**
 * The big scooter photo with its name over a soft dark gradient.
 * (A gradient, not a blur: blur is expensive on mid-range GPUs.)
 * It is a shared element, so it animates into the Profile screen.
 */
@Composable
fun CoverPhotoCard(
    cover: Photo?,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 4f / 3f,
) {
    // No photo yet: a soft teal card with the scooter icon and dark text.
    // With a photo: a dark fade at the bottom so white text stays readable.
    val hasPhoto = cover != null
    val textColor = if (hasPhoto) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
    Box(modifier.fillMaxWidth().aspectRatio(aspectRatio)) {
        if (hasPhoto) {
            PhotoImage(
                path = cover?.path,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxSize()
                    .sharedElement(SharedKeys.VEHICLE_COVER)
                    .clip(MaterialTheme.shapes.large),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.65f))),
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .sharedElement(SharedKeys.VEHICLE_COVER)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.TopEnd,
            ) {
                Icon(
                    Icons.Rounded.TwoWheeler, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    modifier = Modifier.padding(20.dp).size(88.dp),
                )
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = textColor.copy(alpha = 0.8f), maxLines = 1)
        }
    }
}

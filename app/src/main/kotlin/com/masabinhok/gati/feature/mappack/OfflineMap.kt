package com.masabinhok.gati.feature.mappack

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.SecondaryButton
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.map.DefaultCamera
import com.masabinhok.gati.map.GatiMap
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapLine
import com.masabinhok.gati.map.MapPin
import com.masabinhok.gati.ui.common.LocalIsDark

/**
 * The map, if the offline pack is installed; otherwise a friendly card
 * explaining how to get it. Every other screen uses this.
 */
@Composable
fun OfflineMap(
    modifier: Modifier = Modifier,
    lines: List<MapLine> = emptyList(),
    pins: List<MapPin> = emptyList(),
    me: LatLng? = null,
    camera: MapCamera = DefaultCamera,
    onLongPress: ((LatLng) -> Unit)? = null,
    onTap: ((LatLng) -> Unit)? = null,
    onGetMap: () -> Unit,
    viewModel: MapPackViewModel = hiltViewModel(),
) {
    val pack by viewModel.installed.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val current = pack
    if (current != null) {
        GatiMap(current, LocalIsDark.current, modifier, lines, pins, me, camera, onLongPress, onTap)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Map, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                Text(stringResource(R.string.mappack_missing_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text(
                    stringResource(R.string.mappack_missing_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                progress?.let { LinearProgressIndicator(progress = { it }) }
                Spacer(Modifier.height(4.dp))
                SecondaryButton(stringResource(R.string.mappack_get), onClick = onGetMap)
            }
        }
    }
}

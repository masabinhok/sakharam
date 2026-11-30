package com.masabinhok.gati.feature.trips

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.designsystem.theme.StatNumberStyle
import com.masabinhok.gati.feature.mappack.OfflineMap
import com.masabinhok.gati.map.DefaultCamera
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapLine
import com.masabinhok.gati.ui.common.LocalDateFormatter
import java.util.Locale

/**
 * Record a ride: a full-screen map with your live track, big numbers, and the
 * Start/Stop button at the bottom. Keeps recording with the screen off.
 */
@Composable
fun RecordScreen(
    onBack: () -> Unit,
    onFinished: (rideId: Long) -> Unit,
    onGetMap: () -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val s by viewModel.recording.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true) { haptics.confirm(); viewModel.startRecording() }
    }

    // When recording stops, go and save the ride.
    LaunchedEffect(s.finishedRideId) {
        s.finishedRideId?.let { id -> viewModel.consumeFinished(); onFinished(id) }
    }

    Box(Modifier.fillMaxSize()) {
        val me = s.last?.latLng
        OfflineMap(
            modifier = Modifier.fillMaxSize(),
            lines = listOf(MapLine("track", s.line, MaterialTheme.colorScheme.primary, 6f)),
            me = me,
            camera = me?.let { MapCamera.Center(it, 16.0) } ?: DefaultCamera,
            onGetMap = onGetMap,
        )
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
            GatiCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(f.digits(String.format(Locale.US, "%.2f", s.distanceM / 1000)), "km")
                    Stat(f.digits(String.format(Locale.US, "%d:%02d", s.movingTimeS / 60, s.movingTimeS % 60)), stringResource(R.string.record_time))
                    Stat(f.digits(String.format(Locale.US, "%.0f", s.speedMps * 3.6)), "km/h")
                }
                if (s.recording && (s.last?.accuracyM ?: 99f) > 25f) {
                    Text(stringResource(R.string.record_waiting_gps), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                if (s.recording) {
                    PrimaryButton(stringResource(R.string.record_stop), icon = Icons.Rounded.Stop, onClick = { haptics.confirm(); viewModel.stopRecording() })
                } else {
                    PrimaryButton(stringResource(R.string.record_start), icon = Icons.Rounded.FiberManualRecord, onClick = {
                        val perms = buildList {
                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                            add(Manifest.permission.ACCESS_COARSE_LOCATION)
                            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        permissions.launch(perms.toTypedArray())
                    })
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = StatNumberStyle)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

package com.masabinhok.gati.feature.tracker

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.rememberListPadding

/**
 * Short riding and care tips for 125 cc scooters. The text lives in
 * strings.xml (English + Nepali). These are general guidance: your owner's
 * manual always wins.
 */
enum class Tip(val id: String, val icon: ImageVector, @StringRes val title: Int, @StringRes val body: Int) {
    MAIN_STAND("main_stand", Icons.Rounded.KeyboardDoubleArrowUp, R.string.tip_main_stand_title, R.string.tip_main_stand_body),
    STARTING("starting", Icons.Rounded.PowerSettingsNew, R.string.tip_starting_title, R.string.tip_starting_body),
    COMBI_BRAKE("combi_brake", Icons.Rounded.StopCircle, R.string.tip_brake_title, R.string.tip_brake_body),
    RAIN("rain", Icons.Rounded.Thunderstorm, R.string.tip_rain_title, R.string.tip_rain_body),
    MONSOON("monsoon", Icons.Rounded.Grain, R.string.tip_monsoon_title, R.string.tip_monsoon_body),
    CVT("cvt", Icons.Rounded.Sync, R.string.tip_cvt_title, R.string.tip_cvt_body),
}

@Composable
fun TipsScreen(
    onBack: () -> Unit,
    onOpenTip: (String) -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val read = state.tipsRead
    GatiScaffold(
        title = stringResource(R.string.feature_tips),
        subtitle = stringResource(R.string.tips_subtitle, Tip.entries.count { it.id in read }, Tip.entries.size),
        onBack = onBack,
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(Tip.entries, key = { it.id }) { tip ->
                GatiCard(onClick = { onOpenTip(tip.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TipBadge(tip.icon, 48)
                        Spacer(Modifier.width(16.dp))
                        Text(stringResource(tip.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (tip.id in read) Icon(Icons.Rounded.CheckCircle, stringResource(R.string.tips_read), tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            item {
                Text(stringResource(R.string.tips_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun TipDetailScreen(
    tipId: String,
    onBack: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val tip = Tip.entries.firstOrNull { it.id == tipId } ?: return
    // Opening a tip ticks it as read.
    LaunchedEffect(tip) { viewModel.markTipRead(tip.id) }
    GatiScaffold(title = stringResource(tip.title), onBack = onBack) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                // "Illustration": a big icon on a soft teal-to-green gradient.
                Box(
                    Modifier.fillMaxWidth().aspectRatio(2f).clip(MaterialTheme.shapes.large)
                        .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)))),
                    contentAlignment = Alignment.Center,
                ) { Icon(tip.icon, null, Modifier.size(88.dp), tint = MaterialTheme.colorScheme.onSurface) }
            }
            item {
                GatiCard { Text(stringResource(tip.body), style = MaterialTheme.typography.bodyLarge) }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.tips_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TipBadge(icon: ImageVector, sizeDp: Int) {
    Box(
        Modifier.size(sizeDp.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
}

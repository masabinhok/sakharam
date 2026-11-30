package com.masabinhok.gati.feature.me

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.SecondaryButton
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.ui.common.LocalDateFormatter

/** Step-by-step guide to set Gati to "Unrestricted" on a Samsung phone. */
@Composable
fun BatteryGuideScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val unrestricted = rememberBatteryUnrestricted()

    GatiScaffold(
        title = stringResource(R.string.battery_title),
        subtitle = stringResource(R.string.battery_subtitle),
        onBack = onBack,
        bottomBar = {
            BottomActionBar { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!unrestricted) {
                    PrimaryButton(stringResource(R.string.battery_allow), onClick = { Battery.requestUnrestricted(context) })
                }
                SecondaryButton(
                    stringResource(R.string.battery_open_settings),
                    onClick = { Battery.openAppSettings(context) },
                    modifier = Modifier.fillMaxWidth(),
                )
            } }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { BatteryStatusCard(unrestricted) }
            item { BatterySteps() }
        }
    }
}

@Composable
fun BatteryStatusCard(unrestricted: Boolean) {
    val tint = if (unrestricted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    GatiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (unrestricted) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    stringResource(if (unrestricted) R.string.battery_status_ok else R.string.battery_status_restricted),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.battery_why),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BatterySteps() {
    val f = LocalDateFormatter.current
    val steps = listOf(
        R.string.battery_step_1,
        R.string.battery_step_2,
        R.string.battery_step_3,
        R.string.battery_step_4,
    )
    GatiCard {
        Text(stringResource(R.string.battery_steps_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.size(12.dp))
        steps.forEachIndexed { index, step ->
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(f.number(index + 1), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(step), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

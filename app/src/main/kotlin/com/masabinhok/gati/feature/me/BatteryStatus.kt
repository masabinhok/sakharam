package com.masabinhok.gati.feature.me

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Whether Gati is "Unrestricted", re-checked every time the screen comes back
 * (e.g. after you return from the Settings app).
 */
@Composable
fun rememberBatteryUnrestricted(): Boolean {
    val context = LocalContext.current
    var unrestricted by remember { mutableStateOf(Battery.isUnrestricted(context)) }
    LifecycleResumeEffect(Unit) {
        unrestricted = Battery.isUnrestricted(context)
        onPauseOrDispose {}
    }
    return unrestricted
}

package com.masabinhok.gati

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import com.masabinhok.gati.core.data.notify.Notifications

/**
 * Long-press the Gati icon on your home screen to see these shortcuts.
 * "Log fuel" jumps straight to the fill-up form.
 */
object AppShortcuts {
    fun publish(context: Context) {
        val logFuel = ShortcutInfoCompat.Builder(context, "log_fuel")
            .setShortLabel(context.getString(R.string.feature_fuel_short))
            .setLongLabel(context.getString(R.string.fuel_log_action))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_fuel))
            .setIntent(Intent(Intent.ACTION_VIEW, Notifications.LINK_LOG_FUEL.toUri()).setPackage(context.packageName))
            .build()
        val park = ShortcutInfoCompat.Builder(context, "park")
            .setShortLabel(context.getString(R.string.parking_short))
            .setLongLabel(context.getString(R.string.parking_here))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_park))
            .setIntent(Intent(Intent.ACTION_VIEW, "gati://park".toUri()).setPackage(context.packageName))
            .build()
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(context, listOf(logFuel, park)) }
    }
}

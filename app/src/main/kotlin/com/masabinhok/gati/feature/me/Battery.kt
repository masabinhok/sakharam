package com.masabinhok.gati.feature.me

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.getSystemService
import androidx.core.net.toUri

/**
 * Samsung phones are strict about apps running in the background: they put
 * "unused" apps to sleep. Ride tracking and reminders need Gati to stay awake,
 * so we ask for the "Unrestricted" battery setting.
 */
object Battery {

    /** True when Android lets Gati run in the background without limits. */
    fun isUnrestricted(context: Context): Boolean =
        context.getSystemService<PowerManager>()?.isIgnoringBatteryOptimizations(context.packageName) == true

    /** Shows Android's "Let app always run in background?" dialog. */
    @SuppressLint("BatteryLife") // Fine for a sideloaded app that tracks rides.
    fun requestUnrestricted(context: Context) {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())
        if (!tryStart(context, direct)) openAppSettings(context)
    }

    /** Opens Settings → Apps → Gati, where Battery → Unrestricted lives on One UI. */
    fun openAppSettings(context: Context) {
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
        if (!tryStart(context, details)) tryStart(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    private fun tryStart(context: Context, intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}

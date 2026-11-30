package com.masabinhok.gati.core.data.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.masabinhok.gati.core.data.R

/**
 * All of Gati's notifications. Tapping one opens the app through a
 * `gati://` link, which the navigation graph turns into the right screen.
 */
object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_QUICK = "quick"
    private const val QUICK_ID = 1

    const val LINK_LOG_FUEL = "gati://fuel/add"
    const val LINK_REMINDERS = "gati://reminders"
    const val LINK_PAPERS = "gati://papers"
    const val LINK_HEALTH = "gati://health"

    /** Channels must exist before posting. Safe to call many times. */
    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_REMINDERS, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = context.getString(R.string.channel_reminders_desc) },
                NotificationChannel(CHANNEL_QUICK, context.getString(R.string.channel_quick), NotificationManager.IMPORTANCE_MIN)
                    .apply { description = context.getString(R.string.channel_quick_desc); setShowBadge(false) },
            ),
        )
    }

    /** Android 13+ needs the user's permission to show notifications. */
    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Builds a PendingIntent that opens a gati:// link inside the app. */
    fun link(context: Context, uri: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, uri.toUri()).setPackage(context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun showReminder(context: Context, id: Int, title: String, text: String, openLink: String) {
        if (!canPost(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_gati)
            .setColor(0xFF0F8B8D.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(link(context, openLink, id))
            .addAction(0, context.getString(R.string.notif_log_fuel), link(context, LINK_LOG_FUEL, id + 10_000))
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // checked in canPost()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    /** The quiet, always-there "Log fuel" notification (optional, off by default). */
    fun showQuickAdd(context: Context) {
        if (!canPost(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_QUICK)
            .setSmallIcon(R.drawable.ic_stat_gati)
            .setColor(0xFF0F8B8D.toInt())
            .setContentTitle(context.getString(R.string.notif_quick_title))
            .setContentText(context.getString(R.string.notif_quick_text))
            .setContentIntent(link(context, LINK_LOG_FUEL, QUICK_ID))
            .addAction(0, context.getString(R.string.notif_log_fuel), link(context, LINK_LOG_FUEL, QUICK_ID + 1))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(QUICK_ID, notification)
    }

    fun hideQuickAdd(context: Context) = NotificationManagerCompat.from(context).cancel(QUICK_ID)
}

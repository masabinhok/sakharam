package com.masabinhok.gati.map.record

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.masabinhok.gati.map.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/**
 * A "foreground service": Android's way to keep work running when the screen is
 * off. It shows an ongoing notification (required, and handy: live distance and
 * a Stop button), which also tells Samsung's battery manager not to kill us.
 */
@AndroidEntryPoint
class RideRecorderService : Service() {

    @Inject lateinit var recorder: RideRecorder

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            scope.launch {
                recorder.stop()
                stopSelfCleanly()
            }
            return START_NOT_STICKY
        }
        createChannel(this)
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(0.0, 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        recorder.start(scope)
        // Refresh the notification about every 10 m / few seconds.
        scope.launch {
            recorder.state.distinctUntilChangedBy { (it.distanceM / 10).toInt() to it.movingTimeS / 5 }.collectLatest { s ->
                if (s.recording) getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(s.distanceM, s.movingTimeS))
            }
        }
        return START_STICKY
    }

    private fun stopSelfCleanly() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(distanceM: Double, seconds: Long): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(Intent.ACTION_VIEW, "gati://record".toUri()).setPackage(packageName).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(this, 1, Intent(this, RideRecorderService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        val text = String.format(Locale.US, "%.2f km · %d:%02d", distanceM / 1000, seconds / 60, seconds % 60)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_ride)
            .setColor(0xFF0F8B8D.toInt())
            .setContentTitle(getString(R.string.recording_title))
            .setContentText(text)
            .setContentIntent(open)
            .addAction(0, getString(R.string.recording_stop), stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        private const val CHANNEL = "ride"
        private const val NOTIFICATION_ID = 42
        private const val ACTION_STOP = "stop"

        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, RideRecorderService::class.java))

        fun stop(context: Context) {
            context.startService(Intent(context, RideRecorderService::class.java).setAction(ACTION_STOP))
        }

        fun createChannel(context: Context) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.channel_ride), NotificationManager.IMPORTANCE_LOW),
            )
        }
    }
}

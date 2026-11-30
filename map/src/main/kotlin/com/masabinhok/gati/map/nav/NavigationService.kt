package com.masabinhok.gati.map.nav

import android.app.Notification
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
import com.masabinhok.gati.core.common.NavEngine
import com.masabinhok.gati.map.R
import com.masabinhok.gati.map.record.RideRecorderService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Keeps riding mode alive with the screen off: GPS, voice prompts and an
 * ongoing notification showing the next turn.
 */
@AndroidEntryPoint
class NavigationService : Service() {
    @Inject lateinit var navigator: Navigator

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            navigator.stop()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val routeId = intent?.getLongExtra(EXTRA_ROUTE, -1L) ?: -1L
        RideRecorderService.createChannel(this)
        ServiceCompat.startForeground(this, ID, notification("…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        if (routeId > 0) navigator.start(scope, routeId)
        scope.launch {
            navigator.state.distinctUntilChangedBy { s -> s.nav?.nextStep?.index to ((s.nav?.distanceToNextM ?: 0.0) / 50).toInt() }.collectLatest { s ->
                val nav = s.nav ?: return@collectLatest
                val text = nav.nextStep?.let { step ->
                    NavEngine.spoken(com.masabinhok.gati.core.common.Announcement(step, NavEngine.roundDistance(nav.distanceToNextM)))
                } ?: getString(R.string.nav_title, s.title)
                getSystemService(NotificationManager::class.java).notify(ID, notification(text))
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(text: String): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(Intent.ACTION_VIEW, "gati://riding".toUri()).setPackage(packageName).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(this, 2, Intent(this, NavigationService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, "ride")
            .setSmallIcon(R.drawable.ic_stat_ride)
            .setColor(0xFF0F8B8D.toInt())
            .setContentTitle(getString(R.string.nav_title, navigator.state.value.title))
            .setContentText(text)
            .setContentIntent(open)
            .addAction(0, getString(R.string.nav_end), stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        private const val ID = 43
        private const val ACTION_STOP = "stop"
        private const val EXTRA_ROUTE = "route"

        fun start(context: Context, routeId: Long) = ContextCompat.startForegroundService(
            context, Intent(context, NavigationService::class.java).putExtra(EXTRA_ROUTE, routeId),
        )

        fun stop(context: Context) {
            context.startService(Intent(context, NavigationService::class.java).setAction(ACTION_STOP))
        }
    }
}

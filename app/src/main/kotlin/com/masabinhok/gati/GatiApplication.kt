package com.masabinhok.gati

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.crossfade
import com.masabinhok.gati.core.data.notify.Notifications
import com.masabinhok.gati.core.data.notify.ReminderWorker
import com.masabinhok.gati.widget.WidgetRefreshWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * The app's entry point, created before any screen.
 *
 * `@HiltAndroidApp` starts Hilt, which builds and hands out our repositories,
 * database etc. Keep this class light: anything slow here delays app start.
 */
@HiltAndroidApp
class GatiApplication : Application(), SingletonImageLoader.Factory, Configuration.Provider {

    /** Lets background workers receive repositories through Hilt. */
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        ReminderWorker.schedule(this)
        WidgetRefreshWorker.schedule(this)
    }

    /** Image loading (Coil): a short crossfade makes photos appear smoothly. */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .crossfade(180)
            .build()
}

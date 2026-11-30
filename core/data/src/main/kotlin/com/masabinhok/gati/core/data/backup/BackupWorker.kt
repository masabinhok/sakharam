package com.masabinhok.gati.core.data.backup

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Weekly automatic Drive backup, only on Wi-Fi and while charging or with enough battery. */
@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val drive: DriveBackup,
    private val secrets: SecretStore,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val pass = secrets.passphrase() ?: return Result.success() // backups not set up
        return when (drive.upload(pass)) {
            null -> Result.success()
            "upload_failed" -> if (runAttemptCount < 3) Result.retry() else Result.failure()
            else -> Result.success() // needs sign-in or setup: nothing to retry
        }
    }

    companion object {
        private const val NAME = "weekly-backup"
        fun schedule(context: Context) = WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            NAME, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<BackupWorker>(7, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build())
                .build(),
        )
        fun cancel(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(NAME)
    }
}

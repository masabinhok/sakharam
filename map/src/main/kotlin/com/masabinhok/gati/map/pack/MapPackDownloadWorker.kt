package com.masabinhok.gati.map.pack

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the map pack from GitHub Releases in the background.
 * Files go to a staging folder first and are checked before replacing the
 * current pack, so a failed or interrupted download changes nothing.
 */
@HiltWorker
class MapPackDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val manager: MapPackManager,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val manifestText = URL(BASE_URL + InstalledPack.MANIFEST).readText()
            val manifest = JSONObject(manifestText)
            val version = manifest.getString("version")
            if (manager.installed.value?.version == version) return@withContext Result.success() // already up to date

            val staging = manager.stagingDir.apply { deleteRecursively(); mkdirs() }
            val files = manifest.getJSONArray("files")
            val total = (0 until files.length()).sumOf { files.getJSONObject(it).getLong("size") }.coerceAtLeast(1)
            var done = 0L
            for (i in 0 until files.length()) {
                val name = files.getJSONObject(i).getString("name")
                done = fetch(BASE_URL + name, File(staging, name), done, total)
            }
            manager.verify(staging, manifest)?.let { return@withContext Result.retry() }
            File(staging, InstalledPack.MANIFEST).writeText(manifestText)
            manager.swapIn(staging)
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun fetch(url: String, dest: File, startDone: Long, total: Long): Long {
        var done = startDone
        var lastReported = 0f
        val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 20_000; readTimeout = 30_000 }
        conn.inputStream.use { input ->
            dest.outputStream().use { out ->
                val buf = ByteArray(1 shl 16)
                while (true) {
                    if (isStopped) throw InterruptedException("cancelled")
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    val p = done.toFloat() / total
                    if (p - lastReported > 0.01f) {
                        lastReported = p
                        setProgress(workDataOf(PROGRESS to p))
                    }
                }
            }
        }
        return done
    }

    companion object {
        const val NAME = "mappack-download"
        const val PROGRESS = "progress"

        /** The release named "mappack" always holds the latest pack. */
        const val BASE_URL = "https://github.com/masabinhok/sakharam/releases/download/mappack/"
    }
}

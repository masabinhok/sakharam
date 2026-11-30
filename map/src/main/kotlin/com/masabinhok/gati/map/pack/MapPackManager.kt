package com.masabinhok.gati.map.pack

import android.content.Context
import android.net.Uri
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** What's installed right now. */
data class InstalledPack(val version: String, val osmDate: String, val dir: File) {
    val tiles: File get() = File(dir, TILES)
    val routing: File get() = File(dir, ROUTING)
    val sizeBytes: Long get() = (tiles.length() + routing.length())

    companion object {
        const val TILES = "kathmandu.pmtiles"
        const val ROUTING = "valhalla_tiles.tar"
        const val MANIFEST = "manifest.json"
    }
}

/**
 * Looks after the offline map pack (vector map + routing graph, ~60–90 MB).
 *
 * It lives in the app's private storage. Getting it there:
 * 1. Download: a background job fetches it from the repo's GitHub release
 *    (only on Wi-Fi), checks every file's sha256 and swaps it in at once,
 *    so a half-finished download can never break the map.
 * 2. Import: copy the three files into `Android/data/<app>/files/mappack-import/`
 *    (e.g. over USB) and tap "Import". Handy without Wi-Fi.
 */
@Singleton
class MapPackManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** The installed pack lives in private internal storage (safe, never visible to other apps). */
    private val root: File get() = context.filesDir
    private val currentDir get() = File(root, "mappack")

    /** Drop-off folder you can reach over USB: Android/data/<app>/files/mappack-import. */
    val importDir: File get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "mappack-import")

    private val _installed = MutableStateFlow(readInstalled())
    val installed: StateFlow<InstalledPack?> = _installed.asStateFlow()

    /** Download progress 0..1 while the background job runs, null otherwise. */
    val downloadProgress: Flow<Float?> = WorkManager.getInstance(context)
        .getWorkInfosForUniqueWorkFlow(MapPackDownloadWorker.NAME)
        .map { infos ->
            val running = infos.firstOrNull { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }
            running?.progress?.getFloat(MapPackDownloadWorker.PROGRESS, 0f)
        }

    fun refresh() { _installed.value = readInstalled() }

    /** Starts (or keeps) a download. [wifiOnly] = wait for an unmetered network. */
    fun download(wifiOnly: Boolean = true) {
        val request = OneTimeWorkRequestBuilder<MapPackDownloadWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .setRequiresStorageNotLow(true)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(MapPackDownloadWorker.NAME, ExistingWorkPolicy.KEEP, request)
    }

    fun cancelDownload() = WorkManager.getInstance(context).cancelUniqueWork(MapPackDownloadWorker.NAME)

    /** Imports the pack from the import folder. Returns null on success, or a short reason. */
    suspend fun importFromFolder(): String? = withContext(Dispatchers.IO) {
        val tiles = File(importDir, InstalledPack.TILES)
        val routing = File(importDir, InstalledPack.ROUTING)
        if (!tiles.exists() || !routing.exists()) return@withContext "missing"
        val staging = File(root, "mappack.new").apply { deleteRecursively(); mkdirs() }
        // Copy (not rename): the import folder is on a different storage area.
        tiles.copyTo(File(staging, InstalledPack.TILES), overwrite = true)
        routing.copyTo(File(staging, InstalledPack.ROUTING), overwrite = true)
        val manifest = File(importDir, InstalledPack.MANIFEST)
        if (manifest.exists()) {
            verify(staging, JSONObject(manifest.readText()))?.let { return@withContext it }
            manifest.copyTo(File(staging, InstalledPack.MANIFEST), overwrite = true)
        } else {
            File(staging, InstalledPack.MANIFEST).writeText("""{"version":"imported","osmDate":""}""")
        }
        swapIn(staging)
        importDir.deleteRecursively() // free the space
        null
    }

    /** Copies one picked file (from the system file picker) into the import folder. */
    suspend fun stageFromUri(uri: Uri, name: String) = withContext(Dispatchers.IO) {
        importDir.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { input ->
            File(importDir, name).outputStream().use { input.copyTo(it) }
        }
    }

    fun delete() {
        currentDir.deleteRecursively()
        refresh()
    }

    /** Checks sizes and sha256 against the manifest. Returns null if all good. */
    internal fun verify(dir: File, manifest: JSONObject): String? {
        val files = manifest.optJSONArray("files") ?: return null
        for (i in 0 until files.length()) {
            val f = files.getJSONObject(i)
            val file = File(dir, f.getString("name"))
            if (!file.exists()) return "missing ${f.getString("name")}"
            if (file.length() != f.getLong("size")) return "size ${f.getString("name")}"
            if (sha256(file) != f.getString("sha256")) return "checksum ${f.getString("name")}"
        }
        return null
    }

    /** Replaces the current pack with [staging] using renames (near-instant, all-or-nothing). */
    internal fun swapIn(staging: File) {
        val old = File(root, "mappack.old").apply { deleteRecursively() }
        if (currentDir.exists()) currentDir.renameTo(old)
        staging.renameTo(currentDir)
        old.deleteRecursively()
        refresh()
    }

    internal val stagingDir: File get() = File(root, "mappack.new")

    private fun readInstalled(): InstalledPack? {
        val dir = currentDir
        if (!File(dir, InstalledPack.TILES).exists() || !File(dir, InstalledPack.ROUTING).exists()) return null
        val manifest = runCatching { JSONObject(File(dir, InstalledPack.MANIFEST).readText()) }.getOrNull()
        return InstalledPack(manifest?.optString("version").orEmpty().ifBlank { "?" }, manifest?.optString("osmDate").orEmpty(), dir)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(1 shl 16)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

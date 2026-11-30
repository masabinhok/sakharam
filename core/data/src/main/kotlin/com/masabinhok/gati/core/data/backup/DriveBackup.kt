package com.masabinhok.gati.core.data.backup

import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Uploads encrypted backups to Google Drive's hidden "app data" folder:
 * only Gati can see it (it doesn't appear in your Drive file list), and it
 * uses the narrow `drive.appdata` permission, not access to your other files.
 *
 * Needs a one-time Google Cloud setup (an OAuth client for this app's package
 * name and signing key). Until then, authorize() reports NOT_CONFIGURED and
 * the Export/Import file options still work.
 */
@Singleton
class DriveBackup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backups: BackupManager,
) {
    private val request = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.appdata")))
        .build()

    /** Can we use Drive right now? */
    sealed interface Access {
        data object Ready : Access
        /** Google wants you to confirm once: show this. */
        data class NeedsConsent(val intent: android.app.PendingIntent) : Access
        /** No OAuth client is registered for this app yet (or Play services failed). */
        data object NotConfigured : Access
    }

    suspend fun access(): Access {
        val r = authorize() ?: return Access.NotConfigured
        val pi = r.pendingIntent
        return if (r.hasResolution() && pi != null) Access.NeedsConsent(pi) else Access.Ready
    }

    /** The Google sign-in result: a token, or something the user must tap through first. */
    private suspend fun authorize(): AuthorizationResult? = suspendCancellableCoroutine { cont ->
        Identity.getAuthorizationClient(context).authorize(request)
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resume(null) }
    }

    /** Encrypts a backup and uploads it. Keeps the newest 3 backups. Returns null on success, else a reason. */
    suspend fun upload(passphrase: CharArray): String? = withContext(Dispatchers.IO) {
        val auth = authorize() ?: return@withContext "not_configured"
        val token = auth.accessToken ?: return@withContext "needs_signin"
        val file = File(context.cacheDir, "gati-backup.gatibk")
        try {
            file.outputStream().use { backups.export(it, passphrase) }
            uploadFile(token, file, "gati-${Instant.now().toEpochMilli()}.gatibk")
            prune(token, keep = 3)
            null
        } catch (e: Exception) {
            "upload_failed"
        } finally {
            file.delete()
        }
    }

    /** Downloads the newest backup to a temporary file, or null if there is none. */
    suspend fun downloadLatest(): File? = withContext(Dispatchers.IO) {
        val token = authorize()?.accessToken ?: return@withContext null
        val id = list(token).firstOrNull()?.first ?: return@withContext null
        val out = File(context.cacheDir, "gati-restore.gatibk")
        open("https://www.googleapis.com/drive/v3/files/$id?alt=media", token).inputStream.use { input ->
            out.outputStream().use { input.copyTo(it) }
        }
        out
    }

    private fun uploadFile(token: String, file: File, name: String) {
        val boundary = "gati${System.nanoTime()}"
        val conn = open("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart", token).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            setChunkedStreamingMode(1 shl 16)
        }
        conn.outputStream.use { out ->
            val meta = JSONObject().put("name", name).put("parents", org.json.JSONArray().put("appDataFolder"))
            out.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray())
            file.inputStream().use { it.copyTo(out) }
            out.write("\r\n--$boundary--\r\n".toByteArray())
        }
        check(conn.responseCode in 200..299) { "Drive upload failed: ${conn.responseCode}" }
    }

    /** (id, name) of backups, newest first. */
    private fun list(token: String): List<Pair<String, String>> {
        val conn = open("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&orderBy=createdTime%20desc&fields=files(id,name)", token)
        val files = JSONObject(conn.inputStream.bufferedReader().readText()).getJSONArray("files")
        return (0 until files.length()).map { files.getJSONObject(it).let { f -> f.getString("id") to f.getString("name") } }
    }

    private fun prune(token: String, keep: Int) {
        list(token).drop(keep).forEach { (id, _) ->
            open("https://www.googleapis.com/drive/v3/files/$id", token).apply { requestMethod = "DELETE" }.responseCode
        }
    }

    private fun open(url: String, token: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        setRequestProperty("Authorization", "Bearer $token")
        connectTimeout = 20_000
        readTimeout = 60_000
    }
}

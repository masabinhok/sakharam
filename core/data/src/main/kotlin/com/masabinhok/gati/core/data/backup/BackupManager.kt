package com.masabinhok.gati.core.data.backup

import android.content.Context
import com.masabinhok.gati.core.database.GatiDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Makes and restores encrypted backups of everything you entered:
 * the database (scooter, papers, fuel, rides, places…), your settings and
 * your photos. The offline map is NOT included (it can be downloaded again).
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: GatiDatabase,
) {
    private val dbFile get() = context.getDatabasePath(GatiDatabase.NAME)
    private val datastoreDir get() = File(context.filesDir, "datastore")
    private val photosDir get() = File(context.filesDir, "photos")

    /** Writes an encrypted backup to [out]. Returns the number of files saved. */
    suspend fun export(out: OutputStream, passphrase: CharArray): Int = withContext(Dispatchers.IO) {
        // Fold the write-ahead log into the main DB file so one file has everything.
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        var count = 0
        BackupCrypto.encrypt(out, passphrase).use { encrypted ->
            ZipOutputStream(encrypted).use { zip ->
                fun add(file: File, name: String) {
                    if (!file.isFile) return
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    count++
                }
                add(dbFile, "db/${GatiDatabase.NAME}")
                datastoreDir.listFiles()?.forEach { add(it, "datastore/${it.name}") }
                photosDir.walkTopDown().filter { it.isFile }.forEach { add(it, "photos/${it.relativeTo(photosDir).path}") }
            }
        }
        count
    }

    /**
     * Restores a backup. Everything is unpacked and checked in a staging folder
     * first; your current data is only replaced if that succeeds. The app must
     * restart afterwards (see [restartApp]).
     */
    suspend fun restore(input: InputStream, passphrase: CharArray) = withContext(Dispatchers.IO) {
        val staging = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        try {
            ZipInputStream(BackupCrypto.decrypt(input, passphrase)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val target = File(staging, entry.name).canonicalFile
                    // Never write outside the staging folder (protects against crafted files).
                    if (!target.path.startsWith(staging.canonicalPath + File.separator)) continue
                    target.parentFile?.mkdirs()
                    target.outputStream().use { zip.copyTo(it) }
                }
            }
        } catch (e: NotABackupException) {
            throw e
        } catch (e: IOException) {
            throw WrongPassphraseException()
        } catch (e: java.security.GeneralSecurityException) {
            throw WrongPassphraseException()
        }
        val newDb = File(staging, "db/${GatiDatabase.NAME}")
        if (!newDb.isFile) throw NotABackupException()

        database.close()
        listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).forEach { it.delete() }
        newDb.copyTo(dbFile, overwrite = true)
        File(staging, "datastore").listFiles()?.forEach { it.copyTo(File(datastoreDir, it.name), overwrite = true) }
        File(staging, "photos").takeIf { it.isDirectory }?.let { src ->
            photosDir.deleteRecursively()
            src.copyRecursively(photosDir, overwrite = true)
        }
        staging.deleteRecursively()
    }

    /** Relaunches the app so it opens the restored database fresh. */
    fun restartApp() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }
}

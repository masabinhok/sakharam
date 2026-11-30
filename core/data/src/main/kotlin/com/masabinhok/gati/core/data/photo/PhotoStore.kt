package com.masabinhok.gati.core.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

/** Result of saving a photo: where the full image and thumbnail now live. */
data class StoredPhoto(val path: String, val thumbnailPath: String, val width: Int, val height: Int)

/**
 * Copies photos (from the camera or gallery) into the app's private folder.
 *
 * Why copy? The original may be deleted or moved later, and private storage
 * needs no permissions. Each photo is resized to at most 2048 px (sharp enough
 * for a full-screen view, ~0.5 MB) plus a 512 px thumbnail for fast lists.
 */
@Singleton
class PhotoStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val photoDir get() = File(context.filesDir, "photos").apply { mkdirs() }
    private val thumbDir get() = File(photoDir, "thumbs").apply { mkdirs() }

    /** Reads [uri], fixes its rotation, and saves a full copy + thumbnail. Runs off the main thread. */
    suspend fun import(uri: Uri): StoredPhoto = withContext(Dispatchers.IO) {
        val rotation = readRotation(uri)
        val full = decodeScaled(uri, maxSide = FULL_SIZE).rotate(rotation)
        val name = "${UUID.randomUUID()}.jpg"
        val fullFile = File(photoDir, name)
        val thumbFile = File(thumbDir, name)
        try {
            full.saveJpeg(fullFile, quality = 88)
            val thumb = full.scaleDown(THUMB_SIZE)
            thumb.saveJpeg(thumbFile, quality = 80)
            if (thumb !== full) thumb.recycle()
            StoredPhoto(fullFile.absolutePath, thumbFile.absolutePath, full.width, full.height)
        } finally {
            full.recycle()
        }
    }

    /** Deletes the files of a photo we own. Built-in asset photos are left alone. */
    suspend fun delete(path: String, thumbnailPath: String) = withContext(Dispatchers.IO) {
        listOf(path, thumbnailPath)
            .filter { it.startsWith(context.filesDir.absolutePath) }
            .forEach { File(it).delete() }
    }

    /** Decodes at a reduced size straight away, so a 50 MP photo never fills memory. */
    private fun decodeScaled(uri: Uri, maxSide: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Not an image" }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, opts) }
            ?: error("Could not decode image")
        return bitmap.scaleDown(maxSide)
    }

    private fun readRotation(uri: Uri): Int = runCatching {
        context.contentResolver.openInputStream(uri).use { stream ->
            when (ExifInterface(requireNotNull(stream)).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }
    }.getOrDefault(0)

    private fun Bitmap.rotate(degrees: Int): Bitmap {
        if (degrees == 0) return this
        val rotated = Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
        if (rotated !== this) recycle()
        return rotated
    }

    private fun Bitmap.scaleDown(maxSide: Int): Bitmap {
        val longest = max(width, height)
        if (longest <= maxSide) return this
        val factor = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(this, (width * factor).roundToInt(), (height * factor).roundToInt(), true)
    }

    private fun Bitmap.saveJpeg(file: File, quality: Int) {
        file.outputStream().use { compress(Bitmap.CompressFormat.JPEG, quality, it) }
    }

    private companion object {
        const val FULL_SIZE = 2048
        const val THUMB_SIZE = 512
    }
}

package com.masabinhok.gati.core.model

import java.time.Instant

/** What a photo belongs to. Stored as text in the database. */
enum class PhotoOwner { VEHICLE, DOCUMENT, PLACE, MEMORY }

/**
 * A photo saved inside the app's private storage.
 *
 * [path] is either an absolute file path, or an `file:///android_asset/...`
 * URI for the built-in default scooter photos.
 */
data class Photo(
    val id: Long = 0,
    val owner: PhotoOwner,
    val ownerId: Long,
    val path: String,
    val thumbnailPath: String,
    val width: Int,
    val height: Int,
    val addedAt: Instant,
) {
    val isBuiltIn: Boolean get() = path.startsWith(ASSET_PREFIX)

    companion object {
        const val ASSET_PREFIX = "file:///android_asset/"
    }
}

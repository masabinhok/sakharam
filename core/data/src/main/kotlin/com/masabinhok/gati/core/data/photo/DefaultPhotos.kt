package com.masabinhok.gati.core.data.photo

import android.content.Context
import com.masabinhok.gati.core.model.Photo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The default scooter photos bundled in the APK (assets/default_scooty/).
 * They are copied in at build time from the repo's scooty-photos/ folder.
 * If that folder was empty, [paths] is empty and the UI shows a drawn placeholder.
 */
@Singleton
class DefaultPhotos @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val paths: List<String> by lazy {
        val files = runCatching { context.assets.list(FOLDER) }.getOrNull().orEmpty().sorted()
        files.map { "${Photo.ASSET_PREFIX}$FOLDER/$it" }
    }

    /** The default cover photo, or null when no photos were bundled. */
    val cover: String? get() = paths.firstOrNull()

    private companion object {
        const val FOLDER = "default_scooty"
    }
}

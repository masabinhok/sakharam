package com.masabinhok.gati.core.data

import android.net.Uri
import com.masabinhok.gati.core.data.photo.PhotoStore
import com.masabinhok.gati.core.database.dao.PhotoDao
import com.masabinhok.gati.core.database.entity.PhotoEntity
import com.masabinhok.gati.core.database.entity.asModel
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.core.model.PhotoOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Saves, lists and deletes photos for any feature (vehicle gallery, papers...). */
@Singleton
class PhotoRepository @Inject constructor(
    private val photoDao: PhotoDao,
    private val photoStore: PhotoStore,
) {
    fun observe(owner: PhotoOwner, ownerId: Long): Flow<List<Photo>> =
        photoDao.observeFor(owner.name, ownerId).map { list -> list.map { it.asModel() } }

    fun observeAll(owner: PhotoOwner): Flow<List<Photo>> =
        photoDao.observeAllFor(owner.name).map { list -> list.map { it.asModel() } }

    /** Copies each picked image into app storage and records it. Returns the new photo ids. */
    suspend fun add(owner: PhotoOwner, ownerId: Long, uris: List<Uri>): List<Long> = uris.map { uri ->
        val stored = photoStore.import(uri)
        photoDao.insert(
            PhotoEntity(
                owner = owner.name,
                ownerId = ownerId,
                path = stored.path,
                thumbnailPath = stored.thumbnailPath,
                width = stored.width,
                height = stored.height,
                addedAtMillis = Instant.now().toEpochMilli(),
            ),
        )
    }

    suspend fun delete(photo: Photo) {
        photoDao.delete(photo.id)
        photoStore.delete(photo.path, photo.thumbnailPath)
    }
}

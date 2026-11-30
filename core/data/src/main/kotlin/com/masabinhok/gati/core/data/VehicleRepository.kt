package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.data.photo.DefaultPhotos
import com.masabinhok.gati.core.database.dao.PhotoDao
import com.masabinhok.gati.core.database.dao.VehicleDao
import com.masabinhok.gati.core.database.entity.PhotoEntity
import com.masabinhok.gati.core.database.entity.asModel
import com.masabinhok.gati.core.database.entity.toEntity
import com.masabinhok.gati.core.model.ScooterDefaults
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.core.model.Vehicle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Everything about "my scooty": the profile and its photos.
 * Screens talk to this class, never to the database directly.
 */
@Singleton
class VehicleRepository @Inject constructor(
    private val vehicleDao: VehicleDao,
    private val photoDao: PhotoDao,
    private val photoRepository: PhotoRepository,
    private val defaultPhotos: DefaultPhotos,
) {
    val vehicle: Flow<Vehicle?> = vehicleDao.observeMain().map { it?.asModel() }

    /** Gallery photos of the main vehicle, oldest first. */
    val photos: Flow<List<Photo>> = photoRepository.observeAll(PhotoOwner.VEHICLE)

    /**
     * Creates the scooter on first launch, prefilled with default scooter facts,
     * and adds the bundled factory photos to its gallery.
     */
    suspend fun createDefault(nickname: String, plate: String): Vehicle {
        vehicleDao.getMain()?.let { return it.asModel() }
        val id = vehicleDao.upsert(
            Vehicle(nickname = nickname, model = ScooterDefaults.MODEL, colour = ScooterDefaults.COLOUR, plate = plate).toEntity(),
        )
        var coverId: Long? = null
        defaultPhotos.paths.forEachIndexed { index, path ->
            val photoId = photoDao.insert(
                PhotoEntity(
                    owner = PhotoOwner.VEHICLE.name, ownerId = id, path = path, thumbnailPath = path,
                    width = 0, height = 0,
                    // Keep the bundled order: the first file first.
                    addedAtMillis = Instant.now().toEpochMilli() + index,
                ),
            )
            if (index == 0) coverId = photoId
        }
        vehicleDao.setCover(id, coverId)
        return requireNotNull(vehicleDao.getMain()).asModel()
    }

    suspend fun update(vehicle: Vehicle) {
        vehicleDao.upsert(vehicle.toEntity())
    }

    suspend fun setCover(vehicleId: Long, photoId: Long?) = vehicleDao.setCover(vehicleId, photoId)

    /** Deletes a gallery photo; if it was the cover, the cover falls back to the first remaining photo. */
    suspend fun deletePhoto(vehicle: Vehicle, photo: Photo) {
        photoRepository.delete(photo)
        if (vehicle.coverPhotoId == photo.id) vehicleDao.setCover(vehicle.id, null)
    }
}

package com.masabinhok.gati.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.core.model.PhotoOwner
import java.time.Instant

/**
 * The `photo` table. One table serves every feature: a photo says who owns it
 * with [owner] (e.g. "VEHICLE") and [ownerId] (that row's id).
 * The index makes "all photos of X" queries fast.
 */
@Entity(tableName = "photo", indices = [Index("owner", "ownerId")])
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val owner: String,
    val ownerId: Long,
    val path: String,
    val thumbnailPath: String,
    val width: Int,
    val height: Int,
    val addedAtMillis: Long,
)

fun PhotoEntity.asModel() = Photo(
    id = id,
    owner = PhotoOwner.valueOf(owner),
    ownerId = ownerId,
    path = path,
    thumbnailPath = thumbnailPath,
    width = width,
    height = height,
    addedAt = Instant.ofEpochMilli(addedAtMillis),
)

fun Photo.toEntity() = PhotoEntity(
    id = id,
    owner = owner.name,
    ownerId = ownerId,
    path = path,
    thumbnailPath = thumbnailPath,
    width = width,
    height = height,
    addedAtMillis = addedAt.toEpochMilli(),
)

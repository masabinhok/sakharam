package com.masabinhok.gati.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.masabinhok.gati.core.model.Difficulty
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Memory
import com.masabinhok.gati.core.model.PackingItem
import com.masabinhok.gati.core.model.Place
import java.time.LocalDate

// Phase 3 tables: bucket-list places, their packing lists and your memories.

@Entity(tableName = "place")
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val lat: Double?,
    val lng: Double?,
    val difficulty: String,
    val distanceKm: Double?,
    val notes: String,
    val guide: String,
    val coverPhotoId: Long?,
    val visited: Boolean,
)

fun PlaceEntity.asModel() = Place(
    id, name, if (lat != null && lng != null) LatLng(lat, lng) else null,
    Difficulty.valueOf(difficulty), distanceKm, notes, guide, coverPhotoId, visited,
)
fun Place.toEntity() = PlaceEntity(id, name, location?.lat, location?.lng, difficulty.name, distanceKm, notes, guide, coverPhotoId, visited)

/** Deleting a place also deletes its packing items (CASCADE). */
@Entity(
    tableName = "packing_item",
    foreignKeys = [ForeignKey(entity = PlaceEntity::class, parentColumns = ["id"], childColumns = ["placeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("placeId")],
)
data class PackingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val placeId: Long,
    val text: String,
    val checked: Boolean,
)

fun PackingItemEntity.asModel() = PackingItem(id, placeId, text, checked)
fun PackingItem.toEntity() = PackingItemEntity(id, placeId, text, checked)

@Entity(
    tableName = "memory",
    foreignKeys = [ForeignKey(entity = PlaceEntity::class, parentColumns = ["id"], childColumns = ["placeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("placeId")],
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val placeId: Long,
    val epochDay: Long,
    val text: String,
    val rating: Int,
    val rideId: Long?,
)

fun MemoryEntity.asModel() = Memory(id, placeId, LocalDate.ofEpochDay(epochDay), text, rating, rideId)
fun Memory.toEntity() = MemoryEntity(id, placeId, date.toEpochDay(), text, rating, rideId)

package com.masabinhok.gati.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.masabinhok.gati.core.model.Vehicle
import java.time.LocalDate

/**
 * The `vehicle` table. Entities are the database's view of the data; the rest
 * of the app uses the plain [Vehicle] model. `asModel()` / `toEntity()` convert.
 *
 * Calendar dates are stored as "epoch days" (days since 1 Jan 1970), which
 * sort correctly and need no time zone.
 */
@Entity(tableName = "vehicle")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val model: String,
    val colour: String,
    val purchaseEpochDay: Long?,
    val plate: String,
    val chassisNumber: String,
    val engineNumber: String,
    val coverPhotoId: Long?,
    val tankLitres: Double,
    val claimedKmpl: Double,
)

fun VehicleEntity.asModel() = Vehicle(
    id = id,
    nickname = nickname,
    model = model,
    colour = colour,
    purchaseDate = purchaseEpochDay?.let(LocalDate::ofEpochDay),
    plate = plate,
    chassisNumber = chassisNumber,
    engineNumber = engineNumber,
    coverPhotoId = coverPhotoId,
    tankLitres = tankLitres,
    claimedKmpl = claimedKmpl,
)

fun Vehicle.toEntity() = VehicleEntity(
    id = id,
    nickname = nickname,
    model = model,
    colour = colour,
    purchaseEpochDay = purchaseDate?.toEpochDay(),
    plate = plate,
    chassisNumber = chassisNumber,
    engineNumber = engineNumber,
    coverPhotoId = coverPhotoId,
    tankLitres = tankLitres,
    claimedKmpl = claimedKmpl,
)

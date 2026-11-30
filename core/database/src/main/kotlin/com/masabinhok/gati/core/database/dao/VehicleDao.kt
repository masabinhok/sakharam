package com.masabinhok.gati.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.masabinhok.gati.core.database.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow

/** Queries for the `vehicle` table. A `Flow` re-emits whenever the table changes. */
@Dao
interface VehicleDao {
    /** The first (main) vehicle. */
    @Query("SELECT * FROM vehicle ORDER BY id LIMIT 1")
    fun observeMain(): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicle ORDER BY id LIMIT 1")
    suspend fun getMain(): VehicleEntity?

    @Upsert
    suspend fun upsert(vehicle: VehicleEntity): Long

    @Query("UPDATE vehicle SET coverPhotoId = :photoId WHERE id = :vehicleId")
    suspend fun setCover(vehicleId: Long, photoId: Long?)
}

package com.masabinhok.gati.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.masabinhok.gati.core.database.entity.PhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photo WHERE owner = :owner AND ownerId = :ownerId ORDER BY addedAtMillis, id")
    fun observeFor(owner: String, ownerId: Long): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photo WHERE owner = :owner ORDER BY addedAtMillis, id")
    fun observeAllFor(owner: String): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photo WHERE id = :id")
    suspend fun get(id: Long): PhotoEntity?

    @Insert
    suspend fun insert(photo: PhotoEntity): Long

    @Query("DELETE FROM photo WHERE id = :id")
    suspend fun delete(id: Long)
}

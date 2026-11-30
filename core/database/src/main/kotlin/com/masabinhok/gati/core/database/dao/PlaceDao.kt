package com.masabinhok.gati.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.masabinhok.gati.core.database.entity.MemoryEntity
import com.masabinhok.gati.core.database.entity.PackingItemEntity
import com.masabinhok.gati.core.database.entity.PlaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {
    @Query("SELECT * FROM place ORDER BY visited, name COLLATE NOCASE")
    fun observeAll(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM place WHERE id = :id")
    fun observe(id: Long): Flow<PlaceEntity?>

    @Query("SELECT COUNT(*) FROM place") suspend fun count(): Int

    @Upsert suspend fun upsert(place: PlaceEntity): Long
    @Query("DELETE FROM place WHERE id = :id") suspend fun delete(id: Long)
    @Query("UPDATE place SET visited = :visited WHERE id = :id") suspend fun setVisited(id: Long, visited: Boolean)
    @Query("UPDATE place SET coverPhotoId = :photoId WHERE id = :id") suspend fun setCover(id: Long, photoId: Long?)

    @Query("SELECT * FROM packing_item WHERE placeId = :placeId ORDER BY id")
    fun observePacking(placeId: Long): Flow<List<PackingItemEntity>>
    @Insert suspend fun insertPacking(items: List<PackingItemEntity>)
    @Update suspend fun updatePacking(item: PackingItemEntity)
    @Query("DELETE FROM packing_item WHERE id = :id") suspend fun deletePacking(id: Long)
    @Query("UPDATE packing_item SET checked = 0 WHERE placeId = :placeId") suspend fun resetPacking(placeId: Long)

    @Query("SELECT * FROM memory ORDER BY epochDay DESC, id DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>
    @Upsert suspend fun upsertMemory(memory: MemoryEntity): Long
    @Query("DELETE FROM memory WHERE id = :id") suspend fun deleteMemory(id: Long)
}

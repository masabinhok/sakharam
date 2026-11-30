package com.masabinhok.gati.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.masabinhok.gati.core.database.entity.DocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM document ORDER BY id")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM document WHERE type = :type")
    fun observeByType(type: String): Flow<DocumentEntity?>

    /** Inserts only the rows that don't exist yet (unique `type`). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(documents: List<DocumentEntity>)

    @Update
    suspend fun update(document: DocumentEntity)
}

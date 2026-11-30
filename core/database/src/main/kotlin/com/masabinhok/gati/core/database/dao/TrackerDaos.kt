package com.masabinhok.gati.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.masabinhok.gati.core.database.entity.ExpenseEntity
import com.masabinhok.gati.core.database.entity.FuelEntryEntity
import com.masabinhok.gati.core.database.entity.OdometerReadingEntity
import com.masabinhok.gati.core.database.entity.PartChangeEntity
import com.masabinhok.gati.core.database.entity.PartIntervalEntity
import com.masabinhok.gati.core.database.entity.ReminderEntity
import com.masabinhok.gati.core.database.entity.ServiceRecordEntity
import com.masabinhok.gati.core.database.entity.TipReadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuel_entry ORDER BY odometerKm DESC, atMillis DESC")
    fun observeAll(): Flow<List<FuelEntryEntity>>

    @Query("SELECT * FROM fuel_entry ORDER BY atMillis DESC LIMIT 1")
    suspend fun latest(): FuelEntryEntity?

    @Upsert suspend fun upsert(entry: FuelEntryEntity): Long

    @Query("DELETE FROM fuel_entry WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expense ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Upsert suspend fun upsert(expense: ExpenseEntity): Long

    @Query("DELETE FROM expense WHERE id = :id") suspend fun delete(id: Long)

    @Query("DELETE FROM expense WHERE serviceId = :serviceId") suspend fun deleteForService(serviceId: Long)
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM service_record ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<ServiceRecordEntity>>

    @Query("SELECT * FROM part_change ORDER BY epochDay DESC, odometerKm DESC")
    fun observePartChanges(): Flow<List<PartChangeEntity>>

    @Insert suspend fun insert(record: ServiceRecordEntity): Long
    @Insert suspend fun insertParts(changes: List<PartChangeEntity>)
    @Insert suspend fun insertPart(change: PartChangeEntity): Long

    @Query("DELETE FROM service_record WHERE id = :id") suspend fun deleteRecord(id: Long)
    @Query("DELETE FROM part_change WHERE serviceId = :serviceId") suspend fun deletePartsFor(serviceId: Long)
    @Query("DELETE FROM part_change WHERE id = :id") suspend fun deletePart(id: Long)

    /** Saves a service visit and the parts changed during it, all-or-nothing. */
    @Transaction
    suspend fun insertWithParts(record: ServiceRecordEntity, parts: (Long) -> List<PartChangeEntity>): Long {
        val id = insert(record)
        insertParts(parts(id))
        return id
    }
}

@Dao
interface PartIntervalDao {
    @Query("SELECT * FROM part_interval") fun observeAll(): Flow<List<PartIntervalEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIfMissing(items: List<PartIntervalEntity>)
    @Upsert suspend fun upsert(item: PartIntervalEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminder ORDER BY id") fun observeAll(): Flow<List<ReminderEntity>>
    @Query("SELECT * FROM reminder") suspend fun getAll(): List<ReminderEntity>
    @Query("SELECT COUNT(*) FROM reminder") suspend fun count(): Int
    @Upsert suspend fun upsert(reminder: ReminderEntity): Long
    @Insert suspend fun insertAll(items: List<ReminderEntity>)
    @Query("DELETE FROM reminder WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface OdometerDao {
    @Query("SELECT * FROM odometer_reading ORDER BY atMillis DESC") fun observeAll(): Flow<List<OdometerReadingEntity>>
    @Insert suspend fun insert(reading: OdometerReadingEntity): Long
}

@Dao
interface TipDao {
    @Query("SELECT * FROM tip_read") fun observeAll(): Flow<List<TipReadEntity>>
    @Upsert suspend fun markRead(read: TipReadEntity)
}

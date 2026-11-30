package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.database.dao.ParkingDao
import com.masabinhok.gati.core.database.entity.asModel
import com.masabinhok.gati.core.database.entity.toEntity
import com.masabinhok.gati.core.model.ParkingSpot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** "Where did I park?" One active spot at a time, plus a short history. */
@Singleton
class ParkingRepository @Inject constructor(private val dao: ParkingDao) {
    val recent: Flow<List<ParkingSpot>> = dao.observeRecent().map { list -> list.map { it.asModel() } }
    val active: Flow<ParkingSpot?> = recent.map { list -> list.firstOrNull { it.active } }

    suspend fun park(spot: ParkingSpot): Long {
        dao.clearActive()
        return dao.insert(spot.toEntity())
    }

    suspend fun clear() = dao.clearActive()
    suspend fun delete(id: Long) = dao.delete(id)
}

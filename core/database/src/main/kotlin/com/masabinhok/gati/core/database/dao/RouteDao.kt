package com.masabinhok.gati.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.masabinhok.gati.core.database.entity.MapErrorEntity
import com.masabinhok.gati.core.database.entity.ParkingSpotEntity
import com.masabinhok.gati.core.database.entity.RideEntity
import com.masabinhok.gati.core.database.entity.RidePointEntity
import com.masabinhok.gati.core.database.entity.RouteEntity
import com.masabinhok.gati.core.database.entity.RouteStepEntity
import com.masabinhok.gati.core.database.entity.TripEntity
import com.masabinhok.gati.core.database.entity.TripRunEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RideDao {
    @Insert suspend fun insert(ride: RideEntity): Long
    @Upsert suspend fun upsert(ride: RideEntity)
    @Insert suspend fun insertPoints(points: List<RidePointEntity>)

    @Query("SELECT * FROM ride WHERE id = :id") suspend fun get(id: Long): RideEntity?
    @Query("SELECT * FROM ride WHERE endedAtMillis IS NOT NULL ORDER BY startedAtMillis DESC") fun observeFinished(): Flow<List<RideEntity>>
    /** A ride without an end time means the app was killed mid-recording. */
    @Query("SELECT * FROM ride WHERE endedAtMillis IS NULL ORDER BY id DESC LIMIT 1") suspend fun unfinished(): RideEntity?
    @Query("SELECT * FROM ride_point WHERE rideId = :rideId ORDER BY atMillis") suspend fun points(rideId: Long): List<RidePointEntity>
    @Query("DELETE FROM ride WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface RouteDao {
    @Query("SELECT * FROM trip ORDER BY isDaily DESC, name COLLATE NOCASE") fun observeTrips(): Flow<List<TripEntity>>
    @Query("SELECT * FROM trip") suspend fun trips(): List<TripEntity>
    @Query("SELECT * FROM route ORDER BY createdAtMillis") fun observeRoutes(): Flow<List<RouteEntity>>
    @Query("SELECT * FROM route WHERE id = :id") suspend fun route(id: Long): RouteEntity?
    @Query("SELECT * FROM route_step WHERE routeId = :routeId ORDER BY idx") suspend fun steps(routeId: Long): List<RouteStepEntity>
    @Query("SELECT * FROM route_step WHERE routeId = :routeId ORDER BY idx") fun observeSteps(routeId: Long): Flow<List<RouteStepEntity>>

    @Upsert suspend fun upsertTrip(trip: TripEntity): Long
    @Query("DELETE FROM trip WHERE id = :id") suspend fun deleteTrip(id: Long)
    @Query("UPDATE trip SET isDaily = (id = :id)") suspend fun setDaily(id: Long)
    @Query("UPDATE trip SET isDaily = 0") suspend fun clearDaily()

    @Insert suspend fun insertRoute(route: RouteEntity): Long
    @Insert suspend fun insertSteps(steps: List<RouteStepEntity>)
    @Query("UPDATE route SET name = :name WHERE id = :id") suspend fun renameRoute(id: Long, name: String)
    @Query("DELETE FROM route WHERE id = :id") suspend fun deleteRoute(id: Long)

    /** Saves a route and its steps together. */
    @Transaction
    suspend fun insertRouteWithSteps(route: RouteEntity, steps: (Long) -> List<RouteStepEntity>): Long {
        val id = insertRoute(route)
        insertSteps(steps(id))
        return id
    }

    @Insert suspend fun insertRun(run: TripRunEntity)
    @Query("SELECT * FROM trip_run WHERE tripId = :tripId ORDER BY startedAtMillis DESC LIMIT 30") suspend fun runs(tripId: Long): List<TripRunEntity>
    @Query("SELECT * FROM trip_run ORDER BY startedAtMillis DESC") fun observeRuns(): Flow<List<TripRunEntity>>

    @Insert suspend fun insertMapError(e: MapErrorEntity)
    @Query("SELECT * FROM map_error ORDER BY atMillis DESC") fun observeMapErrors(): Flow<List<MapErrorEntity>>
    @Query("DELETE FROM map_error WHERE id = :id") suspend fun deleteMapError(id: Long)
}

@Dao
interface ParkingDao {
    @Query("SELECT * FROM parking_spot ORDER BY atMillis DESC LIMIT 20") fun observeRecent(): Flow<List<ParkingSpotEntity>>
    /** Parking a new spot clears the old "current" one. */
    @Query("UPDATE parking_spot SET active = 0") suspend fun clearActive()
    @Insert suspend fun insert(spot: ParkingSpotEntity): Long
    @Query("DELETE FROM parking_spot WHERE id = :id") suspend fun delete(id: Long)
}

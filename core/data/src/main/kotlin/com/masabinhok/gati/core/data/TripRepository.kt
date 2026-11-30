package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.database.dao.RideDao
import com.masabinhok.gati.core.database.dao.RouteDao
import com.masabinhok.gati.core.database.entity.RideEntity
import com.masabinhok.gati.core.database.entity.RidePointEntity
import com.masabinhok.gati.core.database.entity.TripRunEntity
import com.masabinhok.gati.core.database.entity.asModel
import com.masabinhok.gati.core.database.entity.toEntity
import com.masabinhok.gati.core.model.MapErrorReport
import com.masabinhok.gati.core.model.Ride
import com.masabinhok.gati.core.model.Route
import com.masabinhok.gati.core.model.RouteStep
import com.masabinhok.gati.core.model.TrackPoint
import com.masabinhok.gati.core.model.Trip
import com.masabinhok.gati.core.model.TripWithRoutes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Recorded rides, trips, routes and their stored turn-by-turn steps. */
@Singleton
class TripRepository @Inject constructor(
    private val routeDao: RouteDao,
    private val rideDao: RideDao,
) {
    val trips: Flow<List<TripWithRoutes>> = combine(routeDao.observeTrips(), routeDao.observeRoutes()) { trips, routes ->
        val byTrip = routes.map { it.asModel() }.groupBy { it.tripId }
        trips.map { TripWithRoutes(it.asModel(), byTrip[it.id].orEmpty()) }
    }

    val rides: Flow<List<Ride>> = rideDao.observeFinished().map { list -> list.map { it.asModel() } }
    val mapErrors: Flow<List<MapErrorReport>> = routeDao.observeMapErrors().map { list -> list.map { it.asModel() } }

    suspend fun allTrips(): List<Trip> = routeDao.trips().map { it.asModel() }
    suspend fun route(id: Long): Route? = routeDao.route(id)?.asModel()
    suspend fun steps(routeId: Long): List<RouteStep> = routeDao.steps(routeId).map { it.asModel() }
    fun observeSteps(routeId: Long): Flow<List<RouteStep>> = routeDao.observeSteps(routeId).map { l -> l.map { it.asModel() } }

    suspend fun saveTrip(trip: Trip): Long = routeDao.upsertTrip(trip.toEntity()).let { if (trip.id == 0L) it else trip.id }
    suspend fun deleteTrip(id: Long) = routeDao.deleteTrip(id)
    suspend fun setDaily(id: Long?) = if (id == null) routeDao.clearDaily() else routeDao.setDaily(id)

    /** Saves a route with its steps (all or nothing). Returns the new route id. */
    suspend fun saveRoute(route: Route, steps: List<RouteStep>): Long =
        routeDao.insertRouteWithSteps(route.toEntity()) { id -> steps.map { it.toEntity(id) } }

    suspend fun renameRoute(id: Long, name: String) = routeDao.renameRoute(id, name)
    suspend fun deleteRoute(id: Long) = routeDao.deleteRoute(id)

    // ── Rides ──
    suspend fun startRide(at: Instant): Long = rideDao.insert(RideEntity(0, at.toEpochMilli(), null, 0.0, 0, 0f, ""))
    suspend fun addPoints(rideId: Long, points: List<TrackPoint>) = rideDao.insertPoints(
        points.map { RidePointEntity(0, rideId, it.at.toEpochMilli(), it.lat, it.lng, it.accuracyM, it.speedMps, it.bearing) },
    )
    suspend fun ridePoints(rideId: Long): List<TrackPoint> = rideDao.points(rideId).map { it.asModel() }
    suspend fun ride(id: Long): Ride? = rideDao.get(id)?.asModel()
    suspend fun finishRide(ride: Ride) = rideDao.upsert(ride.toEntity())
    suspend fun unfinishedRide(): Ride? = rideDao.unfinished()?.asModel()
    suspend fun deleteRide(id: Long) = rideDao.delete(id)

    // ── Daily trip timing (Phase 5) ──
    suspend fun addRun(tripId: Long, routeId: Long?, startedAt: Instant, durationS: Long) =
        routeDao.insertRun(TripRunEntity(0, tripId, routeId, startedAt.toEpochMilli(), durationS))
    suspend fun runDurations(tripId: Long): List<Pair<Instant, Long>> =
        routeDao.runs(tripId).map { Instant.ofEpochMilli(it.startedAtMillis) to it.durationS }

    // ── Map error reports ──
    suspend fun addMapError(report: MapErrorReport) = routeDao.insertMapError(report.toEntity())
    suspend fun deleteMapError(id: Long) = routeDao.deleteMapError(id)
}

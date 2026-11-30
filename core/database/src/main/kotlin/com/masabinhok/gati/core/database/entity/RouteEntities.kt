package com.masabinhok.gati.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Maneuver
import com.masabinhok.gati.core.model.MapErrorReport
import com.masabinhok.gati.core.model.MapErrorType
import com.masabinhok.gati.core.model.Ride
import com.masabinhok.gati.core.model.Route
import com.masabinhok.gati.core.model.RouteEngine
import com.masabinhok.gati.core.model.RouteSource
import com.masabinhok.gati.core.model.RouteStep
import com.masabinhok.gati.core.model.TrackPoint
import com.masabinhok.gati.core.model.Trip
import java.time.Instant

// Phase 4–5 tables: recorded rides, trips, routes and their steps.

@Entity(tableName = "ride")
data class RideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val distanceM: Double,
    val movingTimeS: Long,
    val maxSpeedMps: Float,
    val polyline: String,
)

fun RideEntity.asModel() = Ride(id, Instant.ofEpochMilli(startedAtMillis), endedAtMillis?.let(Instant::ofEpochMilli), distanceM, movingTimeS, maxSpeedMps, polyline)
fun Ride.toEntity() = RideEntity(id, startedAt.toEpochMilli(), endedAt?.toEpochMilli(), distanceM, movingTimeS, maxSpeedMps, polyline)

/** Raw GPS fixes, written in batches while recording (survives a crash mid-ride). */
@Entity(
    tableName = "ride_point",
    foreignKeys = [ForeignKey(entity = RideEntity::class, parentColumns = ["id"], childColumns = ["rideId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("rideId")],
)
data class RidePointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rideId: Long,
    val atMillis: Long,
    val lat: Double,
    val lng: Double,
    val accuracyM: Float,
    val speedMps: Float?,
    val bearing: Float?,
)

fun RidePointEntity.asModel() = TrackPoint(lat, lng, Instant.ofEpochMilli(atMillis), accuracyM, speedMps, bearing)

@Entity(tableName = "trip")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startLat: Double,
    val startLng: Double,
    val endLat: Double,
    val endLng: Double,
    val startName: String,
    val endName: String,
    val isDaily: Boolean,
)

fun TripEntity.asModel() = Trip(id, name, LatLng(startLat, startLng), LatLng(endLat, endLng), startName, endName, isDaily)
fun Trip.toEntity() = TripEntity(id, name, start.lat, start.lng, end.lat, end.lng, startName, endName, isDaily)

@Entity(
    tableName = "route",
    foreignKeys = [ForeignKey(entity = TripEntity::class, parentColumns = ["id"], childColumns = ["tripId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("tripId")],
)
data class RouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val name: String,
    val source: String,
    val engine: String,
    val distanceM: Double,
    val durationS: Long,
    val turnCount: Int,
    val polyline: String,
    /** Via points as "lat,lng;lat,lng". */
    val vias: String,
    val rideId: Long?,
    val createdAtMillis: Long,
)

fun RouteEntity.asModel() = Route(
    id, tripId, name, RouteSource.valueOf(source), RouteEngine.valueOf(engine), distanceM, durationS, turnCount, polyline,
    vias.split(";").filter { it.isNotBlank() }.map { v -> v.split(",").let { LatLng(it[0].toDouble(), it[1].toDouble()) } },
    rideId, Instant.ofEpochMilli(createdAtMillis),
)
fun Route.toEntity() = RouteEntity(
    id, tripId, name, source.name, engine.name, distanceM, durationS, turnCount, polyline,
    vias.joinToString(";") { "${it.lat},${it.lng}" }, rideId, createdAt.toEpochMilli(),
)

@Entity(
    tableName = "route_step",
    foreignKeys = [ForeignKey(entity = RouteEntity::class, parentColumns = ["id"], childColumns = ["routeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("routeId")],
)
data class RouteStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routeId: Long,
    val idx: Int,
    val maneuver: String,
    val instruction: String,
    val street: String,
    val distanceM: Double,
    val lat: Double,
    val lng: Double,
)

fun RouteStepEntity.asModel() = RouteStep(idx, Maneuver.valueOf(maneuver), instruction, street, distanceM, lat, lng)
fun RouteStep.toEntity(routeId: Long) = RouteStepEntity(0, routeId, index, maneuver.name, instruction, street, distanceM, lat, lng)

/** One completed run of a trip (used to learn your usual travel time). */
@Entity(
    tableName = "trip_run",
    foreignKeys = [ForeignKey(entity = TripEntity::class, parentColumns = ["id"], childColumns = ["tripId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("tripId")],
)
data class TripRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val routeId: Long?,
    val startedAtMillis: Long,
    val durationS: Long,
)

@Entity(tableName = "map_error")
data class MapErrorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lat: Double,
    val lng: Double,
    val type: String,
    val note: String,
    val atMillis: Long,
)

fun MapErrorEntity.asModel() = MapErrorReport(id, LatLng(lat, lng), MapErrorType.valueOf(type), note, Instant.ofEpochMilli(atMillis))
fun MapErrorReport.toEntity() = MapErrorEntity(id, location.lat, location.lng, type.name, note, at.toEpochMilli())

@Entity(tableName = "parking_spot")
data class ParkingSpotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lat: Double,
    val lng: Double,
    val atMillis: Long,
    val note: String,
    val photoPath: String?,
    val active: Boolean,
)

fun ParkingSpotEntity.asModel() = com.masabinhok.gati.core.model.ParkingSpot(id, LatLng(lat, lng), Instant.ofEpochMilli(atMillis), note, photoPath, active)
fun com.masabinhok.gati.core.model.ParkingSpot.toEntity() = ParkingSpotEntity(id, location.lat, location.lng, at.toEpochMilli(), note, photoPath, active)

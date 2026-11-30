package com.masabinhok.gati.core.model

import java.time.Instant

/*
 * Phase 4–5 models: recorded rides, trips (one start + one end) and the
 * routes between them, each stored as turn-by-turn steps.
 */

/** One GPS fix from a recorded ride. */
data class TrackPoint(
    val lat: Double,
    val lng: Double,
    val at: Instant,
    /** Horizontal accuracy in metres (smaller is better). */
    val accuracyM: Float = 0f,
    /** Speed in m/s, if the phone reported it. */
    val speedMps: Float? = null,
    val bearing: Float? = null,
) {
    val latLng: LatLng get() = LatLng(lat, lng)
}

/** A ride you recorded with GPS. */
data class Ride(
    val id: Long = 0,
    val startedAt: Instant,
    val endedAt: Instant? = null,
    val distanceM: Double = 0.0,
    val movingTimeS: Long = 0,
    val maxSpeedMps: Float = 0f,
    /** Encoded polyline (precision 6) of the cleaned track. */
    val polyline: String = "",
)

/** A journey between two fixed points, e.g. "Home → Office". It can have several routes. */
data class Trip(
    val id: Long = 0,
    val name: String,
    val start: LatLng,
    val end: LatLng,
    val startName: String = "",
    val endName: String = "",
    /** Pinned as your daily commute (home-screen widget, one-tap start). */
    val isDaily: Boolean = false,
)

/** How a route was added. */
enum class RouteSource { RECORDED, TAPPED, GOOGLE_LINK }

/** Who worked out the turn-by-turn steps. FALLBACK = our simple bearing method. */
enum class RouteEngine { VALHALLA, FALLBACK }

/** One way of getting from a trip's start to its end. */
data class Route(
    val id: Long = 0,
    val tripId: Long,
    val name: String,
    val source: RouteSource,
    val engine: RouteEngine,
    val distanceM: Double,
    val durationS: Long,
    val turnCount: Int,
    /** Encoded polyline (precision 6). */
    val polyline: String,
    /** Via points you tapped or that came from a Google link. */
    val vias: List<LatLng> = emptyList(),
    val rideId: Long? = null,
    val createdAt: Instant = Instant.now(),
)

/** The kind of turn at a step. Drives the big arrow in riding mode. */
enum class Maneuver {
    DEPART, STRAIGHT, SLIGHT_LEFT, LEFT, SHARP_LEFT, SLIGHT_RIGHT, RIGHT, SHARP_RIGHT,
    U_TURN, ROUNDABOUT, MERGE, KEEP_LEFT, KEEP_RIGHT, ARRIVE;

    /** Counts towards "number of turns" when comparing routes. */
    val isTurn: Boolean get() = this !in setOf(DEPART, STRAIGHT, ARRIVE, MERGE)
}

/** One instruction: "In 300 m, turn left onto Ring Road". */
data class RouteStep(
    val index: Int,
    val maneuver: Maneuver,
    val instruction: String,
    val street: String,
    /** Distance from this step to the next one, in metres. */
    val distanceM: Double,
    /** Where the manoeuvre happens. */
    val lat: Double,
    val lng: Double,
)

/** A trip together with its routes, for lists and comparison. */
data class TripWithRoutes(val trip: Trip, val routes: List<Route>)

/** Saved "something's wrong on the map here" note, to send to OpenStreetMap later. */
data class MapErrorReport(
    val id: Long = 0,
    val location: LatLng,
    val type: MapErrorType,
    val note: String,
    val at: Instant = Instant.now(),
)

enum class MapErrorType { MISSING_ROAD, WRONG_ONE_WAY, WRONG_NAME, ROAD_CLOSED, OTHER }

/** Where you parked: one tap saves your location, with an optional photo of the spot. */
data class ParkingSpot(
    val id: Long = 0,
    val location: LatLng,
    val at: Instant = Instant.now(),
    val note: String = "",
    val photoPath: String? = null,
    val active: Boolean = true,
)

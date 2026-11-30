package com.masabinhok.gati.core.model

import java.time.LocalDate

/** How hard a ride is on a light 125 cc scooter. */
enum class Difficulty { EASY, MEDIUM, HARD, OFFROAD }

/** A latitude/longitude pair in degrees (WGS84, like GPS and OpenStreetMap). */
data class LatLng(val lat: Double, val lng: Double)

/** A place on your ride bucket list. */
data class Place(
    val id: Long = 0,
    val name: String,
    val location: LatLng? = null,
    val difficulty: Difficulty = Difficulty.EASY,
    /** One-way distance from home in km (typed, or estimated from the pin). */
    val distanceKm: Double? = null,
    val notes: String = "",
    /** How to get there: route hints, road conditions, best season... */
    val guide: String = "",
    val coverPhotoId: Long? = null,
    val visited: Boolean = false,
)

data class PackingItem(val id: Long = 0, val placeId: Long, val text: String, val checked: Boolean = false)

/** "Mark visited": what you remember from a ride to a place. */
data class Memory(
    val id: Long = 0,
    val placeId: Long,
    val date: LocalDate,
    val text: String = "",
    /** 1 to 5 stars. */
    val rating: Int = 0,
    /** The recorded GPS ride, once ride recording exists (Phase 4). */
    val rideId: Long? = null,
)

/** Default packing list for a new place. You can edit it per place. */
object DefaultPacking {
    val items = listOf(
        "Helmet (and pillion helmet)",
        "Licence + bill book + insurance (originals)",
        "Raincoat",
        "Water bottle",
        "Phone power bank",
        "Warm jacket and gloves",
        "Cash for parking / tea",
        "Puncture repair kit or tyre inflator",
    )
}

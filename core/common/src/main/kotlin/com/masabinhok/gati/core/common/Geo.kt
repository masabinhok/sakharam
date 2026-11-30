package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.LatLng
import java.net.URLDecoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    private const val EARTH_RADIUS_M = 6_371_000.0

    /** Ratna Park, roughly the centre of Kathmandu. Used for "distance from Kathmandu". */
    val KATHMANDU = LatLng(27.7041, 85.3145)

    /** Straight-line ("as the crow flies") distance in metres, using the haversine formula. */
    fun distanceM(a: LatLng, b: LatLng): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val h = sin(dLat / 2).let { it * it } +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2).let { it * it }
        return 2 * EARTH_RADIUS_M * atan2(sqrt(h), sqrt(1 - h))
    }

    /**
     * Finds a coordinate in text you paste: "27.7172, 85.3240", a Google Maps
     * link with "@27.71,85.32", "q=27.71,85.32" or "!3d27.71!4d85.32", or a geo: URI.
     * Returns null when nothing sensible is found.
     */
    fun parseCoordinate(input: String): LatLng? {
        val text = runCatching { URLDecoder.decode(input.trim(), "UTF-8") }.getOrDefault(input.trim())
        // Google's "data=" form: !3d<lat>!4d<lng> is the exact place pin.
        Regex("""!3d(-?\d+\.\d+)!4d(-?\d+\.\d+)""").find(text)?.let { return valid(it.groupValues[1], it.groupValues[2]) }
        // Plain pair anywhere: "@lat,lng", "q=lat,lng", "geo:lat,lng" or just "lat, lng".
        Regex("""(-?\d{1,2}\.\d+)\s*,\s*(-?\d{1,3}\.\d+)""").find(text)?.let { return valid(it.groupValues[1], it.groupValues[2]) }
        return null
    }

    private fun valid(lat: String, lng: String): LatLng? {
        val la = lat.toDoubleOrNull() ?: return null
        val ln = lng.toDoubleOrNull() ?: return null
        return if (la in -90.0..90.0 && ln in -180.0..180.0) LatLng(la, ln) else null
    }
}

package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Maneuver
import com.masabinhok.gati.core.model.RouteStep
import com.masabinhok.gati.core.model.TrackPoint
import com.masabinhok.gati.core.model.Trip
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Geometry helpers for tracks and routes. All distances are in metres. */
object RouteMath {

    /** Total length of a line. */
    fun length(points: List<LatLng>): Double =
        points.zipWithNext().sumOf { (a, b) -> Geo.distanceM(a, b) }

    /** Compass bearing from a to b, 0–360° (0 = north, 90 = east). */
    fun bearing(a: LatLng, b: LatLng): Double {
        val la1 = Math.toRadians(a.lat)
        val la2 = Math.toRadians(b.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val y = sin(dLng) * cos(la2)
        val x = cos(la1) * sin(la2) - sin(la1) * cos(la2) * cos(dLng)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    /** Signed smallest turn from bearing a to bearing b, −180..180 (positive = right). */
    fun turnAngle(a: Double, b: Double): Double {
        var d = (b - a) % 360
        if (d > 180) d -= 360
        if (d < -180) d += 360
        return d
    }

    /**
     * Cleans a raw GPS track before saving or map-matching:
     * drops inaccurate fixes (> 25 m), jitter (< 3 m apart) and impossible
     * jumps (faster than 120 km/h; a 125 cc scooter tops out around 85).
     */
    fun cleanTrack(points: List<TrackPoint>, maxAccuracyM: Float = 25f): List<TrackPoint> {
        val out = ArrayList<TrackPoint>(points.size)
        for (p in points) {
            if (p.accuracyM > maxAccuracyM) continue
            val last = out.lastOrNull()
            if (last != null) {
                val d = Geo.distanceM(last.latLng, p.latLng)
                if (d < 3.0) continue
                val dt = (p.at.toEpochMilli() - last.at.toEpochMilli()) / 1000.0
                if (dt > 0 && d / dt > 120 / 3.6) continue
            }
            out += p
        }
        return out
    }

    /** Thins a line so consecutive points are at least [minGapM] apart (keeps first and last). */
    fun simplify(points: List<LatLng>, minGapM: Double = 15.0): List<LatLng> {
        if (points.size < 3) return points
        val out = mutableListOf(points.first())
        for (p in points.drop(1).dropLast(1)) if (Geo.distanceM(out.last(), p) >= minGapM) out += p
        out += points.last()
        return out
    }

    /**
     * The fallback "turn finder", used when Valhalla isn't available.
     * It walks the line and marks a turn wherever the heading changes by more
     * than 35° and stays changed for at least 20 m. No street names, but it
     * gives riding mode its arrows.
     */
    fun fallbackSteps(line: List<LatLng>): List<RouteStep> {
        val pts = simplify(line, 10.0)
        if (pts.size < 2) return emptyList()
        val steps = mutableListOf<Triple<Int, Maneuver, LatLng>>()
        steps += Triple(0, Maneuver.DEPART, pts.first())
        var i = 1
        while (i < pts.size - 1) {
            val before = bearing(pts[i - 1], pts[i])
            // Look ahead at least 20 m to ignore wiggles.
            var j = i + 1
            while (j < pts.size - 1 && Geo.distanceM(pts[i], pts[j]) < 20) j++
            val after = bearing(pts[i], pts[j])
            val angle = turnAngle(before, after)
            if (abs(angle) > 35) {
                steps += Triple(i, maneuverFor(angle), pts[i])
                i = j
            } else {
                i++
            }
        }
        steps += Triple(pts.lastIndex, Maneuver.ARRIVE, pts.last())

        // Distance from each step to the next.
        val cumulative = DoubleArray(pts.size)
        for (k in 1 until pts.size) cumulative[k] = cumulative[k - 1] + Geo.distanceM(pts[k - 1], pts[k])
        return steps.mapIndexed { n, (idx, m, p) ->
            val next = steps.getOrNull(n + 1)?.first ?: idx
            RouteStep(n, m, "", "", cumulative[next] - cumulative[idx], p.lat, p.lng)
        }
    }

    fun maneuverFor(angle: Double): Maneuver = when {
        angle > 150 || angle < -150 -> Maneuver.U_TURN
        angle > 110 -> Maneuver.SHARP_RIGHT
        angle > 55 -> Maneuver.RIGHT
        angle > 20 -> Maneuver.SLIGHT_RIGHT
        angle < -110 -> Maneuver.SHARP_LEFT
        angle < -55 -> Maneuver.LEFT
        angle < -20 -> Maneuver.SLIGHT_LEFT
        else -> Maneuver.STRAIGHT
    }

    /** Distance at which two trips are considered to share a start or end: 150 m. */
    const val SAME_PLACE_M = 150.0

    /** Finds an existing trip whose start AND end are within 150 m of this route's ends. */
    fun matchingTrip(trips: List<Trip>, start: LatLng, end: LatLng): Trip? =
        trips.filter { Geo.distanceM(it.start, start) <= SAME_PLACE_M && Geo.distanceM(it.end, end) <= SAME_PLACE_M }
            .minByOrNull { Geo.distanceM(it.start, start) + Geo.distanceM(it.end, end) }

    /** Where a position sits relative to a route line. */
    data class Projection(
        /** Distance from the start of the line to the closest point on it. */
        val alongM: Double,
        /** How far the position is from the line (off-route distance). */
        val offsetM: Double,
        val point: LatLng,
        val segmentIndex: Int,
    )

    /**
     * Snaps a position onto a line (closest point). Uses a flat-earth
     * approximation per segment, which is accurate to centimetres at city scale.
     * [hintSegment] limits the search near the last known segment (faster, and
     * avoids jumping to the other side of a loop). [fromSegment] searches only
     * forward from that segment (used to place steps in order along a route).
     */
    fun project(line: List<LatLng>, p: LatLng, cumulative: DoubleArray, hintSegment: Int? = null, fromSegment: Int = 0): Projection {
        require(line.size >= 2)
        val range = if (hintSegment == null) fromSegment.coerceIn(0, line.lastIndex - 1) until line.lastIndex
        else (hintSegment - 5).coerceAtLeast(0) until (hintSegment + 40).coerceAtMost(line.lastIndex)
        var best: Projection? = null
        val mPerDegLat = 111_320.0
        val mPerDegLng = 111_320.0 * cos(Math.toRadians(p.lat))
        for (i in range) {
            val a = line[i]
            val b = line[i + 1]
            val ax = (a.lng - p.lng) * mPerDegLng
            val ay = (a.lat - p.lat) * mPerDegLat
            val bx = (b.lng - p.lng) * mPerDegLng
            val by = (b.lat - p.lat) * mPerDegLat
            val dx = bx - ax
            val dy = by - ay
            val len2 = dx * dx + dy * dy
            val t = if (len2 == 0.0) 0.0 else (-(ax * dx + ay * dy) / len2).coerceIn(0.0, 1.0)
            val cx = ax + t * dx
            val cy = ay + t * dy
            val dist = Math.hypot(cx, cy)
            if (best == null || dist < best.offsetM) {
                val segLen = cumulative[i + 1] - cumulative[i]
                best = Projection(
                    alongM = cumulative[i] + t * segLen,
                    offsetM = dist,
                    point = LatLng(a.lat + t * (b.lat - a.lat), a.lng + t * (b.lng - a.lng)),
                    segmentIndex = i,
                )
            }
        }
        return best!!
    }

    fun cumulative(line: List<LatLng>): DoubleArray {
        val c = DoubleArray(line.size)
        for (k in 1 until line.size) c[k] = c[k - 1] + Geo.distanceM(line[k - 1], line[k])
        return c
    }
}

/**
 * Your usual travel time for a trip: the median of your last 10 runs that
 * started within 2 hours of [hour] (traffic differs morning vs evening),
 * or of all recent runs if there aren't 3 such. Null with no runs.
 */
fun usualDurationS(runs: List<Pair<java.time.Instant, Long>>, hour: Int, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long? {
    if (runs.isEmpty()) return null
    val similar = runs.filter { (start, _) ->
        val h = start.atZone(zone).hour
        kotlin.math.abs(h - hour).let { minOf(it, 24 - it) } <= 2
    }
    val pick = (if (similar.size >= 3) similar else runs).take(10).map { it.second }.sorted()
    return pick[pick.size / 2]
}

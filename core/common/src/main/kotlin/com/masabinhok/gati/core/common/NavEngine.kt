package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Maneuver
import com.masabinhok.gati.core.model.RouteStep

/** What riding mode shows and says after each GPS fix. */
data class NavState(
    /** The next manoeuvre to make. */
    val nextStep: RouteStep?,
    /** Metres until that manoeuvre. */
    val distanceToNextM: Double,
    /** Metres left to the destination. */
    val remainingM: Double,
    /** Where you are, snapped onto the route. */
    val snapped: LatLng,
    /** How far you are from the route line. */
    val offsetM: Double,
    val offRoute: Boolean,
    val arrived: Boolean,
    /** Something to say out loud now, or null. */
    val announcement: Announcement?,
)

/** A voice prompt: either "In 300 metres, turn left" or "Turn left now". */
data class Announcement(val step: RouteStep, val distanceM: Int)

/**
 * Turn-by-turn logic for riding a saved route. Pure Kotlin, no Android, so
 * it's unit-tested. Feed it every GPS fix with [update].
 *
 * - Snaps you onto the route and measures distance along it.
 * - The next step is the first one further along than you.
 * - Announces each turn at ~300 m and ~50 m (once each).
 * - Off-route: more than 40 m from the line for 3 fixes in a row.
 */
class NavEngine(line: List<LatLng>, private val steps: List<RouteStep>) {
    private val line = line
    private val cumulative = RouteMath.cumulative(line)
    private val total = cumulative.last()

    /** Distance along the route of each step's manoeuvre point. */
    private val stepAlong: List<Double> = run {
        // Steps are in order, so each one is searched for only after the previous.
        var from = 0
        steps.map { s ->
            val p = RouteMath.project(line, LatLng(s.lat, s.lng), cumulative, fromSegment = from)
            from = p.segmentIndex
            p.alongM
        }
    }

    private var lastSegment: Int? = null
    private var maxAlong = 0.0
    private var offCount = 0
    private val announcedFar = mutableSetOf<Int>()
    private val announcedNear = mutableSetOf<Int>()

    fun update(position: LatLng): NavState {
        val proj = RouteMath.project(line, position, cumulative, lastSegment)
            .let { local ->
                // If the local search looks wrong (far off), search the whole line once.
                if (local.offsetM > OFF_ROUTE_M && lastSegment != null) RouteMath.project(line, position, cumulative) else local
            }
        lastSegment = proj.segmentIndex
        // Never go backwards (GPS jitter at junctions), unless you clearly turned around.
        val along = if (proj.alongM >= maxAlong - 30) proj.alongM.also { maxAlong = maxOf(maxAlong, it) } else maxAlong

        offCount = if (proj.offsetM > OFF_ROUTE_M) offCount + 1 else 0
        val offRoute = offCount >= OFF_ROUTE_FIXES

        val nextIndex = stepAlong.indexOfFirst { it > along + 5 }.takeIf { it >= 0 }
        val next = nextIndex?.let { steps[it] }
        val toNext = nextIndex?.let { stepAlong[it] - along } ?: (total - along)
        val remaining = (total - along).coerceAtLeast(0.0)
        val arrived = remaining < ARRIVE_M

        var say: Announcement? = null
        if (next != null && !offRoute) {
            val i = nextIndex
            when {
                toNext <= NEAR_M && i !in announcedNear -> { announcedNear += i; announcedFar += i; say = Announcement(next, 0) }
                toNext <= FAR_M && toNext > NEAR_M * 2 && i !in announcedFar -> { announcedFar += i; say = Announcement(next, roundDistance(toNext)) }
            }
        }
        return NavState(next, toNext, remaining, proj.point, proj.offsetM, offRoute, arrived, say)
    }

    companion object {
        const val FAR_M = 300.0
        const val NEAR_M = 50.0
        const val OFF_ROUTE_M = 40.0
        const val OFF_ROUTE_FIXES = 3
        const val ARRIVE_M = 25.0

        /** 287 → 300, 140 → 150: what people expect to hear. */
        fun roundDistance(m: Double): Int = when {
            m >= 1000 -> ((m / 100).toInt()) * 100
            m >= 200 -> ((m / 50 + 0.5).toInt()) * 50
            else -> ((m / 10 + 0.5).toInt()) * 10
        }

        /** English voice prompt (voice is English-only, as planned). Street names are only spoken if Latin. */
        fun spoken(a: Announcement): String {
            val action = when (a.step.maneuver) {
                Maneuver.LEFT -> "turn left"
                Maneuver.RIGHT -> "turn right"
                Maneuver.SLIGHT_LEFT, Maneuver.KEEP_LEFT -> "keep left"
                Maneuver.SLIGHT_RIGHT, Maneuver.KEEP_RIGHT -> "keep right"
                Maneuver.SHARP_LEFT -> "take a sharp left"
                Maneuver.SHARP_RIGHT -> "take a sharp right"
                Maneuver.U_TURN -> "make a U-turn"
                Maneuver.ROUNDABOUT -> "enter the roundabout"
                Maneuver.MERGE -> "merge"
                Maneuver.ARRIVE -> "you will arrive"
                Maneuver.STRAIGHT, Maneuver.DEPART -> "continue straight"
            }
            val street = a.step.street.takeIf { s -> s.isNotBlank() && s.all { it.code < 0x0250 } }?.let { " onto $it" }.orEmpty()
            return if (a.distanceM == 0) "${action.replaceFirstChar(Char::uppercase)}$street now" else "In ${a.distanceM} metres, $action$street"
        }
    }
}

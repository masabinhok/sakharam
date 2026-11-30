package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Maneuver
import com.masabinhok.gati.core.model.TrackPoint
import com.masabinhok.gati.core.model.Trip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RouteMathTest {

    @Test
    fun `polyline round trips`() {
        val pts = listOf(LatLng(27.7041, 85.3145), LatLng(27.7172, 85.324), LatLng(27.6727, 85.4298))
        val decoded = Polyline.decode(Polyline.encode(pts))
        pts.zip(decoded).forEach { (a, b) ->
            assertEquals(a.lat, b.lat, 1e-6)
            assertEquals(a.lng, b.lng, 1e-6)
        }
        // Known value from Google's docs (precision 5).
        assertEquals("_p~iF~ps|U_ulLnnqC_mqNvxq`@", Polyline.encode(listOf(LatLng(38.5, -120.2), LatLng(40.7, -120.95), LatLng(43.252, -126.453)), 5))
    }

    @Test
    fun `turn finder sees a right turn on an L shaped track`() {
        // ~300 m north, then ~300 m east: one right turn.
        val line = (0..30).map { LatLng(27.70 + it * 0.0001, 85.30) } + (1..30).map { LatLng(27.703, 85.30 + it * 0.0001) }
        val steps = RouteMath.fallbackSteps(line)
        assertEquals(Maneuver.DEPART, steps.first().maneuver)
        assertEquals(Maneuver.ARRIVE, steps.last().maneuver)
        assertEquals(1, steps.count { it.maneuver == Maneuver.RIGHT })
    }

    @Test
    fun `cleaning drops inaccurate and impossible fixes`() {
        val t0 = Instant.ofEpochSecond(1_000)
        val pts = listOf(
            TrackPoint(27.700, 85.300, t0, 5f),
            TrackPoint(27.7001, 85.300, t0.plusSeconds(1), 80f), // bad accuracy
            TrackPoint(27.7002, 85.300, t0.plusSeconds(2), 5f),
            TrackPoint(27.800, 85.300, t0.plusSeconds(3), 5f), // 11 km in 1 s
            TrackPoint(27.7004, 85.300, t0.plusSeconds(4), 5f),
        )
        assertEquals(3, RouteMath.cleanTrack(pts).size)
    }

    @Test
    fun `trips match within 150 m at both ends`() {
        val trip = Trip(1, "Home → Office", LatLng(27.7000, 85.3000), LatLng(27.7100, 85.3200))
        assertEquals(trip, RouteMath.matchingTrip(listOf(trip), LatLng(27.7008, 85.3005), LatLng(27.7105, 85.3195)))
        assertNull(RouteMath.matchingTrip(listOf(trip), LatLng(27.7030, 85.3000), LatLng(27.7100, 85.3200)))
    }

    @Test
    fun `projection finds distance along and off the line`() {
        val line = listOf(LatLng(27.70, 85.30), LatLng(27.70, 85.31))
        val c = RouteMath.cumulative(line)
        // A point ~55 m north of the middle.
        val proj = RouteMath.project(line, LatLng(27.7005, 85.305), c)
        assertEquals(c.last() / 2, proj.alongM, 5.0)
        assertTrue(proj.offsetM in 50.0..60.0)
    }
}

class UsualTimeTest {
    @Test
    fun `usual time prefers runs at a similar hour`() {
        val zone = java.time.ZoneOffset.UTC
        fun run(hour: Int, mins: Long) = java.time.LocalDate.of(2026, 11, 1).atTime(hour, 0).toInstant(zone) to mins * 60
        val runs = listOf(run(8, 20), run(9, 22), run(8, 21), run(18, 40), run(18, 45))
        assertEquals(21 * 60L, usualDurationS(runs, 8, zone))
        // Evening has only 2 runs, so all runs count: median of 20,21,22,40,45 = 22.
        assertEquals(22 * 60L, usualDurationS(runs, 18, zone))
        assertNull(usualDurationS(emptyList(), 8, zone))
    }
}

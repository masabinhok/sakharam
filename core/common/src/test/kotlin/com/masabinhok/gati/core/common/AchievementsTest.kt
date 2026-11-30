package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.Ride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class AchievementsTest {
    private fun ride(date: LocalDate, km: Double, hour: Int = 10) =
        Ride(startedAt = date.atTime(hour, 0).toInstant(ZoneOffset.UTC), distanceM = km * 1000)

    @Test
    fun `badges reflect history`() {
        val h = RideHistory(listOf(ride(LocalDate.of(2026, 5, 1), 60.0, hour = 5), ride(LocalDate.of(2026, 6, 1), 50.0)), emptyList(), emptyList(), emptyList(), 1)
        val b = Achievements.badges(h, zone = ZoneOffset.UTC).associateBy { it.badge }
        assertTrue(b.getValue(Badge.FIRST_RIDE).earned)
        assertTrue(b.getValue(Badge.HUNDRED_KM).earned)
        assertFalse(b.getValue(Badge.THOUSAND_KM).earned)
        assertEquals(0.11f, b.getValue(Badge.THOUSAND_KM).progress, 0.001f)
        assertTrue(b.getValue(Badge.EARLY_BIRD).earned)
    }

    @Test
    fun `recap counts only rides in the BS year`() {
        // BS 2083 runs from 14 Apr 2026 to 13 Apr 2027.
        val h = RideHistory(
            listOf(ride(LocalDate.of(2026, 4, 10), 10.0), ride(LocalDate.of(2026, 5, 1), 20.0), ride(LocalDate.of(2026, 5, 2), 30.0)),
            emptyList(), emptyList(), emptyList(), 0,
        )
        val r = Achievements.recap(h, 2083, ZoneOffset.UTC)
        assertEquals(2, r.rides)
        assertEquals(50_000.0, r.distanceM, 0.1)
        assertEquals(30_000.0, r.longestRideM, 0.1)
        assertEquals(1, r.busiestBsMonth) // Baishakh
    }
}

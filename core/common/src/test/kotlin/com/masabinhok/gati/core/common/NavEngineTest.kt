package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Maneuver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavEngineTest {
    // ~1 km north, then a right turn, then ~500 m east.
    private val line = (0..100).map { LatLng(27.70 + it * 0.00009, 85.30) } + (1..50).map { LatLng(27.709, 85.30 + it * 0.0001) }
    private val steps = RouteMath.fallbackSteps(line)
    private fun engine() = NavEngine(line, steps)

    @Test
    fun `announces the turn at about 300 m and 50 m`() {
        val nav = engine()
        val said = mutableListOf<String>()
        for (i in 0..100) nav.update(LatLng(27.70 + i * 0.00009, 85.30)).announcement?.let { said += NavEngine.spoken(it) }
        assertTrue(said.any { it.startsWith("In 300 metres, turn right") || it.startsWith("In 250 metres, turn right") })
        assertTrue(said.any { it == "Turn right now" })
        assertEquals(2, said.count { it.contains("right") })
    }

    @Test
    fun `next step and remaining distance shrink as you ride`() {
        val nav = engine()
        val a = nav.update(LatLng(27.70, 85.30))
        val b = nav.update(LatLng(27.705, 85.30))
        assertEquals(Maneuver.RIGHT, b.nextStep?.maneuver)
        assertTrue(b.remainingM < a.remainingM)
        assertTrue(b.distanceToNextM in 380.0..460.0)
    }

    @Test
    fun `off route only after three far fixes`() {
        val nav = engine()
        nav.update(LatLng(27.70, 85.30))
        val far = LatLng(27.702, 85.3010) // ~100 m east of the line
        assertFalse(nav.update(far).offRoute)
        assertFalse(nav.update(far).offRoute)
        assertTrue(nav.update(far).offRoute)
        assertFalse(nav.update(LatLng(27.7021, 85.30)).offRoute)
    }

    @Test
    fun `arrives at the end`() {
        val nav = engine()
        val s = nav.update(line.last())
        assertTrue(s.arrived)
        assertNotNull(s.snapped)
    }
}

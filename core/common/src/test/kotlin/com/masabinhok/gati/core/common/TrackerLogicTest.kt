package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.Expense
import com.masabinhok.gati.core.model.ExpenseCategory
import com.masabinhok.gati.core.model.FuelEntry
import com.masabinhok.gati.core.model.PartInterval
import com.masabinhok.gati.core.model.Part
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class TrackerLogicTest {

    private fun fill(odo: Double, litres: Double, full: Boolean, day: Int = odo.toInt()) = FuelEntry(
        at = Instant.ofEpochSecond(day * 86_400L), odometerKm = odo, litres = litres,
        pricePerLitrePaisa = 16_000, totalPaisa = (litres * 16_000).toLong(), isFullTank = full,
    )

    @Test
    fun `mileage uses only full to full stretches`() {
        val entries = listOf(
            fill(1000.0, 3.0, full = false), // before any full tank: ignored
            fill(1100.0, 4.0, full = true),  // first full: baseline only
            fill(1200.0, 2.0, full = false), // partial between fulls: counted
            fill(1300.0, 2.0, full = true),  // 200 km on 4 L = 50 km/l
        )
        val points = Mileage.points(entries)
        assertEquals(1, points.size)
        assertEquals(50.0, points[0].kmPerLitre, 0.001)
        assertEquals(200.0, points[0].km, 0.001)
    }

    @Test
    fun `drop alert fires below 85 percent of recent average`() {
        val ok = Mileage.points(listOf(fill(0.0, 1.0, true), fill(100.0, 2.0, true), fill(200.0, 2.0, true)))
        assertFalse(Mileage.hasDropAlert(ok)) // 50 then 50
        val bad = Mileage.points(listOf(fill(0.0, 1.0, true), fill(100.0, 2.0, true), fill(200.0, 2.5, true)))
        assertTrue(Mileage.hasDropAlert(bad)) // 50 then 40 (-20%)
    }

    @Test
    fun `health takes the worse of km and time`() {
        val oil = PartInterval(Part.ENGINE_OIL, intervalKm = 4000, intervalMonths = 12)
        val start = LocalDate.of(2026, 1, 1)
        // 3000 km used (75%) but only ~1 month (8%) -> 25% left
        val h = PartHealth.compute(oil, start, 0.0, currentKm = 3000.0, today = LocalDate.of(2026, 2, 1))!!
        assertEquals(0.25f, h.remaining, 0.01f)
        assertEquals(1000.0, h.kmLeft!!, 0.001)
        // Overdue clamps to 0
        val due = PartHealth.compute(oil, start, 0.0, currentKm = 5000.0, today = start)!!
        assertTrue(due.isDue)
        assertNull(PartHealth.compute(oil, null, null, 100.0))
    }

    @Test
    fun `costs group by category and month`() {
        val fuel = listOf(fill(100.0, 2.0, true))
        val expenses = listOf(
            Expense(date = LocalDate.of(1970, 4, 20), category = ExpenseCategory.PARKING, amountPaisa = 2_000),
        )
        val s = Costs.summarize(fuel, expenses, listOf(0.0, 100.0), ZoneOffset.UTC)
        assertEquals(32_000L + 2_000L, s.totalPaisa)
        assertEquals(2_000L, s.byCategory[CostCategory.PARKING])
        assertEquals(340.0, s.paisaPerKm!!, 0.001)
        assertEquals(1, s.monthly.size)
    }

    @Test
    fun `rupees use lakh grouping`() {
        assertEquals("Rs 1,23,456", Money.format(12_345_600))
        assertEquals("Rs 999", Money.format(99_900))
        assertEquals("Rs 1,000.50", Money.format(100_050, withPaisa = true))
        assertEquals(16_050L, Money.paisaOf(160.5))
    }
}

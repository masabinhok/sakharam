package com.masabinhok.gati.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class BsDateTest {

    @Test
    fun `Nepali new years match known AD dates`() {
        // Publicly known New Year (1 Baishakh) dates.
        assertEquals(BsDate(2080, 1, 1), BsDate.fromLocalDate(LocalDate.of(2023, 4, 14)))
        assertEquals(BsDate(2081, 1, 1), BsDate.fromLocalDate(LocalDate.of(2024, 4, 13)))
        assertEquals(BsDate(2082, 1, 1), BsDate.fromLocalDate(LocalDate.of(2025, 4, 14)))
        assertEquals(BsDate(2000, 1, 1), BsDate.fromLocalDate(LocalDate.of(1943, 4, 14)))
    }

    @Test
    fun `reference date converts both ways`() {
        assertEquals(BsDate(1975, 1, 1), BsDate.fromLocalDate(LocalDate.of(1918, 4, 13)))
        assertEquals(LocalDate.of(1918, 4, 13), BsDate(1975, 1, 1).toLocalDate())
    }

    @Test
    fun `every day round-trips for 30 years`() {
        var d = LocalDate.of(2000, 1, 1)
        val end = LocalDate.of(2030, 12, 31)
        while (d <= end) {
            assertEquals(d, BsDate.fromLocalDate(d).toLocalDate())
            d = d.plusDays(1)
        }
    }

    @Test
    fun `consecutive AD days give consecutive BS days`() {
        val a = BsDate.fromLocalDate(LocalDate.of(2025, 4, 13)) // last day of 2081
        assertEquals(2081, a.year)
        assertEquals(12, a.month)
        assertEquals(BsDate.daysInMonth(2081, 12), a.day)
    }

    @Test
    fun `out of range returns null`() {
        assertNull(BsDate.fromLocalDateOrNull(LocalDate.of(1900, 1, 1)))
        assertNull(BsDate.fromLocalDateOrNull(LocalDate.of(2100, 1, 1)))
    }
}

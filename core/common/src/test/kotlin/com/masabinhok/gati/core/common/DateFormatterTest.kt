package com.masabinhok.gati.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DateFormatterTest {

    private val newYear2082 = LocalDate.of(2025, 4, 14)

    @Test
    fun `english shows BS then AD`() {
        val f = DateFormatter(AppLanguage.ENGLISH, nepaliDigits = true)
        assertEquals("1 Baishakh 2082 · 14 Apr 2025", f.dual(newYear2082))
    }

    @Test
    fun `nepali uses Devanagari month and digits`() {
        val f = DateFormatter(AppLanguage.NEPALI, nepaliDigits = true)
        assertEquals("१ बैशाख २०८२", f.bs(newYear2082))
    }

    @Test
    fun `nepali digits can be turned off`() {
        val f = DateFormatter(AppLanguage.NEPALI, nepaliDigits = false)
        assertEquals("1 बैशाख 2082", f.bs(newYear2082))
    }

    @Test
    fun `digit conversion keeps other characters`() {
        assertEquals("Rs १,२३४.५०", "Rs 1,234.50".toNepaliDigits())
    }
}

package com.masabinhok.gati.core.common

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * A date in the Bikram Sambat (BS) calendar, Nepal's official calendar.
 *
 * [month] is 1-based: 1 = Baishakh … 12 = Chaitra.
 *
 * How the conversion works (simple version): we know that 1 Baishakh 1975 BS
 * was 13 April 1918 AD. To convert any AD date we count the days since then,
 * and walk forward through the table of month lengths in [BsCalendarData].
 */
data class BsDate(val year: Int, val month: Int, val day: Int) : Comparable<BsDate> {

    init {
        require(year in BsCalendarData.FIRST_YEAR..BsCalendarData.LAST_YEAR) { "BS year $year out of range" }
        require(month in 1..12) { "BS month $month out of range" }
        require(day in 1..daysInMonth(year, month)) { "BS day $day out of range for $year/$month" }
    }

    /** Converts back to the Gregorian (AD) calendar. */
    fun toLocalDate(): LocalDate {
        var days = 0L
        for (y in BsCalendarData.FIRST_YEAR until year) days += daysInYear(y)
        for (m in 1 until month) days += daysInMonth(year, m)
        days += day - 1
        return REFERENCE_AD.plusDays(days)
    }

    override fun compareTo(other: BsDate): Int =
        compareValuesBy(this, other, BsDate::year, BsDate::month, BsDate::day)

    companion object {
        /** 1 Baishakh 1975 BS. */
        private val REFERENCE_AD: LocalDate = LocalDate.of(1918, 4, 13)

        /** First and last AD dates we can convert. */
        val MIN_AD: LocalDate = REFERENCE_AD
        val MAX_AD: LocalDate = BsDate(BsCalendarData.LAST_YEAR, 12, daysInMonth(BsCalendarData.LAST_YEAR, 12)).toLocalDate()

        fun daysInMonth(year: Int, month: Int): Int =
            BsCalendarData.MONTH_DAYS[year - BsCalendarData.FIRST_YEAR][month - 1]

        fun daysInYear(year: Int): Int = BsCalendarData.MONTH_DAYS[year - BsCalendarData.FIRST_YEAR].sum()

        /**
         * Converts an AD date to BS, or returns `null` if it falls outside the
         * table (before 1918 or after ~2044 AD).
         */
        fun fromLocalDateOrNull(date: LocalDate): BsDate? {
            if (date < MIN_AD || date > MAX_AD) return null
            var remaining = ChronoUnit.DAYS.between(REFERENCE_AD, date)
            var year = BsCalendarData.FIRST_YEAR
            while (remaining >= daysInYear(year)) {
                remaining -= daysInYear(year)
                year++
            }
            var month = 1
            while (remaining >= daysInMonth(year, month)) {
                remaining -= daysInMonth(year, month)
                month++
            }
            return BsDate(year, month, remaining.toInt() + 1)
        }

        fun fromLocalDate(date: LocalDate): BsDate =
            requireNotNull(fromLocalDateOrNull(date)) { "$date is outside the supported BS range" }
    }
}

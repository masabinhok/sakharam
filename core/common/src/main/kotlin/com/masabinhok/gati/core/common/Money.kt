package com.masabinhok.gati.core.common

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Rupee helpers. Amounts are stored in paisa (Long).
 * Nepal groups digits the South Asian way: 1,23,45,678 (lakh / crore).
 */
object Money {
    fun paisaOf(rupees: Double): Long = (rupees * 100).roundToLong()

    fun rupees(paisa: Long): Double = paisa / 100.0

    /** "Rs 1,23,456" or, with [withPaisa], "Rs 1,23,456.50". */
    fun format(paisa: Long, withPaisa: Boolean = false): String {
        val negative = paisa < 0
        val abs = abs(paisa)
        val whole = abs / 100
        val fraction = abs % 100
        val grouped = groupSouthAsian(whole.toString())
        val body = if (withPaisa && fraction != 0L) "$grouped.${fraction.toString().padStart(2, '0')}" else grouped
        return (if (negative) "-Rs " else "Rs ") + body
    }

    /** 1234567 -> 12,34,567 : last three digits, then groups of two. */
    fun groupSouthAsian(digits: String): String {
        if (digits.length <= 3) return digits
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val pairs = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$pairs,$last3"
    }
}

package com.masabinhok.gati.ui.common

import com.masabinhok.gati.core.common.DateFormatter
import com.masabinhok.gati.core.common.Money
import java.util.Locale
import kotlin.math.roundToLong

// Number formatting that respects the Nepali-digits setting.

/** "Rs 1,23,456" */
fun DateFormatter.money(paisa: Long, withPaisa: Boolean = false): String = digits(Money.format(paisa, withPaisa))

/** "3.4 km" below 100 km (useful for rides), "12,345 km" above (odometer). */
fun DateFormatter.km(km: Double): String =
    if (km < 100) digits(String.format(Locale.US, "%.1f km", km))
    else digits("${Money.groupSouthAsian(km.roundToLong().toString())} km")

/** "48.2 km/l" */
fun DateFormatter.kmpl(value: Double): String = digits(String.format(Locale.US, "%.1f km/l", value))

/** "2.85 L" */
fun DateFormatter.litres(value: Double): String = digits(String.format(Locale.US, "%.2f L", value))

/** Plain decimal for pre-filling text fields: "160" or "160.5". */
fun plainNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.roundToLong().toString() else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

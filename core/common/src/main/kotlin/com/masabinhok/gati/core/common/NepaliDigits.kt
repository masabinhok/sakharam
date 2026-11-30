package com.masabinhok.gati.core.common

/** Turns "2083" into "२०८३". Any non-digit characters are left as they are. */
fun String.toNepaliDigits(): String = buildString(length) {
    for (c in this@toNepaliDigits) {
        append(if (c in '0'..'9') NEPALI_DIGITS[c - '0'] else c)
    }
}

private const val NEPALI_DIGITS = "०१२३४५६७८९"

/** Turns "२०८३" back into "2083" so typed Nepali digits can be parsed. */
fun String.fromNepaliDigits(): String = buildString(length) {
    for (c in this@fromNepaliDigits) {
        val i = NEPALI_DIGITS.indexOf(c)
        append(if (i >= 0) '0' + i else c)
    }
}

/** Parses user-typed numbers like "1,234.5" or "१२३". Returns null if it isn't a number. */
fun String.parseNumber(): Double? = fromNepaliDigits().replace(",", "").trim().toDoubleOrNull()

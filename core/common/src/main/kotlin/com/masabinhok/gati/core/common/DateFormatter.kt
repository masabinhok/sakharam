package com.masabinhok.gati.core.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The languages the app is translated into. */
enum class AppLanguage(val tag: String) {
    ENGLISH("en"), NEPALI("ne");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            if (tag?.startsWith("ne") == true) NEPALI else ENGLISH
    }
}

/**
 * Formats dates the Gati way: Bikram Sambat first, AD second.
 *
 * English: `15 Mangsir 2083 · 1 Dec 2026`
 * Nepali:  `१५ मंसिर २०८३ · १ डिसेम्बर २०२६`
 */
class DateFormatter(
    private val language: AppLanguage,
    private val nepaliDigits: Boolean,
) {
    private val useNepaliDigits = language == AppLanguage.NEPALI && nepaliDigits
    private val adFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag(language.tag))
    private val adShortFormat = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag(language.tag))

    /** "15 Mangsir 2083", or the AD date if it's outside the BS table. */
    fun bs(date: LocalDate): String {
        val bs = BsDate.fromLocalDateOrNull(date) ?: return ad(date)
        return digits("${bs.day} ${monthName(bs.month)} ${bs.year}")
    }

    /** "1 Dec 2026" */
    fun ad(date: LocalDate): String = digits(adFormat.format(date))

    /** "1 Dec" */
    fun adShort(date: LocalDate): String = digits(adShortFormat.format(date))

    /** "15 Mangsir 2083 · 1 Dec 2026" */
    fun dual(date: LocalDate): String = "${bs(date)} · ${ad(date)}"

    /** "Mangsir 2083" */
    fun bsMonthYear(date: LocalDate): String {
        val bs = BsDate.fromLocalDateOrNull(date) ?: return ad(date)
        return digits("${monthName(bs.month)} ${bs.year}")
    }

    fun monthName(month: Int): String =
        if (language == AppLanguage.NEPALI) MONTHS_NE[month - 1] else MONTHS_EN[month - 1]

    /** Formats any number using the user's digit preference. */
    fun number(value: Number): String = digits(value.toString())

    fun digits(text: String): String = if (useNepaliDigits) text.toNepaliDigits() else text

    private companion object {
        val MONTHS_EN = listOf(
            "Baishakh", "Jestha", "Asar", "Shrawan", "Bhadra", "Asoj",
            "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra",
        )
        val MONTHS_NE = listOf(
            "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
            "कात्तिक", "मंसिर", "पुस", "माघ", "फागुन", "चैत",
        )
    }
}

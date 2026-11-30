package com.masabinhok.gati.feature.me

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** The language options shown in Settings. `null` = follow the phone. */
enum class LanguageOption(val tag: String?) { SYSTEM(null), ENGLISH("en"), NEPALI("ne") }

/**
 * Per-app language: Android remembers it for us and restarts the screen
 * in the new language. Works on all Android versions via AppCompat.
 */
object AppLanguages {
    fun current(): LanguageOption {
        val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        return when {
            tag.startsWith("ne") -> LanguageOption.NEPALI
            tag.startsWith("en") -> LanguageOption.ENGLISH
            else -> LanguageOption.SYSTEM
        }
    }

    fun set(option: LanguageOption) {
        AppCompatDelegate.setApplicationLocales(
            option.tag?.let(LocaleListCompat::forLanguageTags) ?: LocaleListCompat.getEmptyLocaleList(),
        )
    }
}

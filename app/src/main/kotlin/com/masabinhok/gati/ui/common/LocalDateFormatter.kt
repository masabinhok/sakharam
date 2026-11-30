package com.masabinhok.gati.ui.common

import androidx.compose.runtime.staticCompositionLocalOf
import com.masabinhok.gati.core.common.AppLanguage
import com.masabinhok.gati.core.common.DateFormatter

/**
 * The date formatter for the current language and digit setting.
 * Any screen can use it: `LocalDateFormatter.current.dual(date)`.
 */
val LocalDateFormatter = staticCompositionLocalOf { DateFormatter(AppLanguage.ENGLISH, nepaliDigits = false) }

/** True when the app is drawing its dark theme (the map style follows it). */
val LocalIsDark = staticCompositionLocalOf { true }

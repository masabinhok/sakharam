package com.masabinhok.gati.core.model

/** Light is the default; dark is available in Me > Theme. */
enum class ThemeMode { DARK, LIGHT, SYSTEM }

/** Preferences the user can change in Me → Settings. */
data class UserSettings(
    val onboardingDone: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    /** Show ०१२३ instead of 0123 when the app language is Nepali. */
    val nepaliDigits: Boolean = true,
    /** Show a quiet, permanent "Log fuel" notification. */
    val quickFuelNotification: Boolean = false,
    /** We ask for notification permission once, right after setup. */
    val notificationPermissionAsked: Boolean = false,
)

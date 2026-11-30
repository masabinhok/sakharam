package com.masabinhok.gati.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.masabinhok.gati.core.model.ThemeMode
import com.masabinhok.gati.core.model.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Small key–value settings stored with Jetpack DataStore (the modern,
 * crash-safe replacement for SharedPreferences).
 *
 * The app language is NOT stored here: Android keeps per-app language itself
 * (see AppCompatDelegate.setApplicationLocales in the app module).
 */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val settings: Flow<UserSettings> = context.settingsStore.data
        .map { p ->
            UserSettings(
                onboardingDone = p[ONBOARDING_DONE] ?: false,
                themeMode = p[THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.LIGHT,
                nepaliDigits = p[NEPALI_DIGITS] ?: true,
                quickFuelNotification = p[QUICK_FUEL] ?: false,
                notificationPermissionAsked = p[NOTIF_ASKED] ?: false,
            )
        }
        .distinctUntilChanged()

    suspend fun setOnboardingDone() {
        context.settingsStore.edit { it[ONBOARDING_DONE] = true }
    }
    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsStore.edit { it[THEME] = mode.name }
    }
    suspend fun setNepaliDigits(enabled: Boolean) {
        context.settingsStore.edit { it[NEPALI_DIGITS] = enabled }
    }

    suspend fun setQuickFuelNotification(enabled: Boolean) {
        context.settingsStore.edit { it[QUICK_FUEL] = enabled }
    }
    suspend fun setNotificationPermissionAsked() {
        context.settingsStore.edit { it[NOTIF_ASKED] = true }
    }

    /** Which version of assets/seed/places.json has been imported (0 = none). */
    suspend fun placesSeedVersion(): Int = context.settingsStore.data.first()[PLACES_SEED] ?: 0
    suspend fun setPlacesSeedVersion(version: Int) {
        context.settingsStore.edit { it[PLACES_SEED] = version }
    }

    private companion object {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME = stringPreferencesKey("theme_mode")
        val NEPALI_DIGITS = booleanPreferencesKey("nepali_digits")
        val QUICK_FUEL = booleanPreferencesKey("quick_fuel_notification")
        val NOTIF_ASKED = booleanPreferencesKey("notification_permission_asked")
        val PLACES_SEED = intPreferencesKey("places_seed_version")
    }
}

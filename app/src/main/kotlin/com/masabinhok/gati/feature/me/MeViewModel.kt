package com.masabinhok.gati.feature.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import com.masabinhok.gati.core.data.SettingsRepository
import com.masabinhok.gati.core.data.notify.Notifications
import dagger.hilt.android.qualifiers.ApplicationContext
import com.masabinhok.gati.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    fun setQuickFuel(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setQuickFuelNotification(enabled)
        if (enabled) Notifications.showQuickAdd(context) else Notifications.hideQuickAdd(context)
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setNepaliDigits(enabled: Boolean) = viewModelScope.launch { settingsRepository.setNepaliDigits(enabled) }
}

package com.masabinhok.gati

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.core.data.DocumentRepository
import com.masabinhok.gati.core.data.ReminderRepository
import com.masabinhok.gati.core.data.SettingsRepository
import com.masabinhok.gati.core.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the activity needs before it can draw the first screen. */
sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val settings: UserSettings) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    documentRepository: DocumentRepository,
    reminderRepository: ReminderRepository,
) : ViewModel() {

    val uiState: StateFlow<MainUiState> = settingsRepository.settings
        .map { MainUiState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)

    init {
        // Make sure the four paper rows exist (cheap, runs in the background).
        viewModelScope.launch {
            documentRepository.ensureRows()
            reminderRepository.ensureDefaults()
        }
    }

    fun onNotificationPermissionAsked() = viewModelScope.launch { settingsRepository.setNotificationPermissionAsked() }
}

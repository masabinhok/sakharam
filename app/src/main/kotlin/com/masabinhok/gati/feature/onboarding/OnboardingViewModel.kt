package com.masabinhok.gati.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.core.data.DocumentRepository
import com.masabinhok.gati.core.data.SettingsRepository
import com.masabinhok.gati.core.data.VehicleRepository
import com.masabinhok.gati.core.data.photo.DefaultPhotos
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds what you type during setup. It's kept in SavedStateHandle so it
 * survives the screen restarting when you switch language on page 1.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val vehicleRepository: VehicleRepository,
    private val documentRepository: DocumentRepository,
    private val settingsRepository: SettingsRepository,
    defaultPhotos: DefaultPhotos,
) : ViewModel() {

    val nickname: StateFlow<String> = savedState.getStateFlow(KEY_NICKNAME, "")
    val plate: StateFlow<String> = savedState.getStateFlow(KEY_PLATE, "")
    val defaultCover: String? = defaultPhotos.cover

    fun setNickname(value: String) { savedState[KEY_NICKNAME] = value }
    fun setPlate(value: String) { savedState[KEY_PLATE] = value }

    /** Creates the scooter and paper rows, then marks setup as done. */
    fun finish(defaultNickname: String, onDone: () -> Unit) {
        viewModelScope.launch {
            vehicleRepository.createDefault(
                nickname = nickname.value.trim().ifBlank { defaultNickname },
                plate = plate.value.trim().uppercase(),
            )
            documentRepository.ensureRows()
            settingsRepository.setOnboardingDone()
            onDone()
        }
    }

    private companion object {
        const val KEY_NICKNAME = "nickname"
        const val KEY_PLATE = "plate"
    }
}

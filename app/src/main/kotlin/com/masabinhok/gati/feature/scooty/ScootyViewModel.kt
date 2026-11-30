package com.masabinhok.gati.feature.scooty

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.core.data.DocumentRepository
import com.masabinhok.gati.core.data.PhotoRepository
import com.masabinhok.gati.core.data.VehicleRepository
import com.masabinhok.gati.core.model.DocumentWithPhotos
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.core.model.Vehicle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Everything the scooter screens show. */
data class ScootyUiState(
    val loading: Boolean = true,
    val vehicle: Vehicle? = null,
    val photos: List<Photo> = emptyList(),
    val documents: List<DocumentWithPhotos> = emptyList(),
) {
    /** The cover photo: the chosen one, else the first photo, else none. */
    val cover: Photo?
        get() = photos.firstOrNull { it.id == vehicle?.coverPhotoId } ?: photos.firstOrNull()
}

/**
 * Shared by the Scooty tab, Profile, Gallery and Share card screens.
 * (Each screen gets its own instance; they all read the same repositories.)
 */
@HiltViewModel
class ScootyViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    private val photoRepository: PhotoRepository,
    documentRepository: DocumentRepository,
) : ViewModel() {

    val uiState: StateFlow<ScootyUiState> = combine(
        vehicleRepository.vehicle,
        vehicleRepository.photos,
        documentRepository.documents,
    ) { vehicle, photos, documents ->
        ScootyUiState(
            loading = false,
            vehicle = vehicle,
            photos = photos.filter { it.ownerId == vehicle?.id },
            documents = documents,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScootyUiState())

    private val _importing = MutableStateFlow(false)
    /** True while new photos are being copied in (shows a progress indicator). */
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    fun update(transform: (Vehicle) -> Vehicle) {
        val current = uiState.value.vehicle ?: return
        viewModelScope.launch { vehicleRepository.update(transform(current)) }
    }

    fun addPhotos(uris: List<Uri>, makeCover: Boolean = false) {
        val vehicle = uiState.value.vehicle ?: return
        viewModelScope.launch {
            _importing.value = true
            try {
                val ids = photoRepository.add(PhotoOwner.VEHICLE, vehicle.id, uris)
                if (makeCover) ids.firstOrNull()?.let { vehicleRepository.setCover(vehicle.id, it) }
            } finally {
                _importing.value = false
            }
        }
    }

    fun setCover(photo: Photo) {
        val vehicle = uiState.value.vehicle ?: return
        viewModelScope.launch { vehicleRepository.setCover(vehicle.id, photo.id) }
    }

    fun deletePhoto(photo: Photo) {
        val vehicle = uiState.value.vehicle ?: return
        viewModelScope.launch { vehicleRepository.deletePhoto(vehicle, photo) }
    }
}

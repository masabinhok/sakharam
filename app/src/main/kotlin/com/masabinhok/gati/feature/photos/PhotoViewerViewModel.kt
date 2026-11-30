package com.masabinhok.gati.feature.photos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.masabinhok.gati.core.data.PhotoRepository
import com.masabinhok.gati.core.data.VehicleRepository
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.ui.navigation.PhotoViewerRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhotoViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val photoRepository: PhotoRepository,
    private val vehicleRepository: VehicleRepository,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<PhotoViewerRoute>()
    val owner: PhotoOwner = PhotoOwner.valueOf(route.owner)
    val startPhotoId: Long = route.photoId

    val photos: StateFlow<List<Photo>?> = photoRepository.observe(owner, route.ownerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setAsCover(photo: Photo) = viewModelScope.launch {
        vehicleRepository.setCover(photo.ownerId, photo.id)
    }

    fun delete(photo: Photo) = viewModelScope.launch {
        if (owner == PhotoOwner.VEHICLE) {
            val vehicle = vehicleRepository.vehicle.filterNotNull().first()
            vehicleRepository.deletePhoto(vehicle, photo)
        } else {
            photoRepository.delete(photo)
        }
    }
}

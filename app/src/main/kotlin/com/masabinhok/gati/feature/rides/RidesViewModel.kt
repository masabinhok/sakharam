package com.masabinhok.gati.feature.rides

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.core.data.PhotoRepository
import com.masabinhok.gati.core.data.PlaceRepository
import com.masabinhok.gati.core.model.Memory
import com.masabinhok.gati.core.model.PackingItem
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.core.model.Place
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A place with what the list needs to draw it. */
data class PlaceCard(val place: Place, val cover: Photo?, val memories: List<Memory>)

/** A memory with its place and photos. */
data class MemoryCard(val memory: Memory, val place: Place?, val photos: List<Photo>)

data class RidesState(
    val loading: Boolean = true,
    val places: List<PlaceCard> = emptyList(),
    val memories: List<MemoryCard> = emptyList(),
) {
    val visitedCount: Int get() = places.count { it.place.visited }
}

/** Shared by the bucket list, place detail, place edit and "mark visited" screens. */
@HiltViewModel
class RidesViewModel @Inject constructor(
    private val repository: PlaceRepository,
    private val photoRepository: PhotoRepository,
) : ViewModel() {

    val state: StateFlow<RidesState> = combine(
        repository.places,
        repository.memories,
        repository.placePhotos(),
        repository.memoryPhotos(),
    ) { places, memories, placePhotos, memoryPhotos ->
        val memoryPhotosById = memoryPhotos.groupBy { it.ownerId }
        val placePhotosById = placePhotos.groupBy { it.ownerId }
        val memoriesByPlace = memories.groupBy { it.placeId }
        val placesById = places.associateBy { it.id }
        RidesState(
            loading = false,
            places = places.map { p ->
                val own = placePhotosById[p.id].orEmpty()
                // Cover: chosen photo > first place photo > first memory photo.
                val cover = own.firstOrNull { it.id == p.coverPhotoId } ?: own.firstOrNull()
                    ?: memoriesByPlace[p.id].orEmpty().firstNotNullOfOrNull { memoryPhotosById[it.id]?.firstOrNull() }
                PlaceCard(p, cover, memoriesByPlace[p.id].orEmpty())
            },
            memories = memories.map { MemoryCard(it, placesById[it.placeId], memoryPhotosById[it.id].orEmpty()) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RidesState())

    init {
        viewModelScope.launch { repository.importSeedIfNeeded() }
    }

    fun packing(placeId: Long): Flow<List<PackingItem>> = repository.packing(placeId)

    fun save(place: Place, onSaved: (Long) -> Unit = {}) = viewModelScope.launch { onSaved(repository.save(place)) }
    fun delete(id: Long) = viewModelScope.launch { repository.delete(id) }
    fun addCoverPhoto(placeId: Long, uris: List<Uri>) = viewModelScope.launch {
        val ids = photoRepository.add(PhotoOwner.PLACE, placeId, uris)
        ids.firstOrNull()?.let { repository.setCover(placeId, it) }
    }

    fun addPacking(placeId: Long, text: String) = viewModelScope.launch { repository.addPacking(placeId, text) }
    fun togglePacking(item: PackingItem) = viewModelScope.launch { repository.togglePacking(item) }
    fun deletePacking(id: Long) = viewModelScope.launch { repository.deletePacking(id) }
    fun resetPacking(placeId: Long) = viewModelScope.launch { repository.resetPacking(placeId) }

    fun saveMemory(memory: Memory, photos: List<Uri>, onDone: () -> Unit) = viewModelScope.launch {
        repository.saveMemory(memory, photos)
        onDone()
    }
    fun deleteMemory(id: Long) = viewModelScope.launch { repository.deleteMemory(id) }
}

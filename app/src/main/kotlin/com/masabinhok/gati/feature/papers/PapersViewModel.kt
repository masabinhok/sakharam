package com.masabinhok.gati.feature.papers

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.masabinhok.gati.core.data.DocumentRepository
import com.masabinhok.gati.core.data.PhotoRepository
import com.masabinhok.gati.core.model.Document
import com.masabinhok.gati.core.model.DocumentType
import com.masabinhok.gati.core.model.DocumentWithPhotos
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.ui.navigation.PaperDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The list of all four papers. */
@HiltViewModel
class PapersViewModel @Inject constructor(
    documentRepository: DocumentRepository,
) : ViewModel() {
    val documents: StateFlow<List<DocumentWithPhotos>?> = documentRepository.documents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** One paper: its details and photos. The type comes from the navigation route. */
@HiltViewModel
class PaperDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val documentRepository: DocumentRepository,
    private val photoRepository: PhotoRepository,
) : ViewModel() {

    val type: DocumentType = DocumentType.valueOf(savedStateHandle.toRoute<PaperDetailRoute>().type)

    val document: StateFlow<DocumentWithPhotos?> = documentRepository.document(type)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    fun update(transform: (Document) -> Document) {
        val current = document.value?.document ?: return
        viewModelScope.launch { documentRepository.update(transform(current)) }
    }

    fun addPhotos(uris: List<Uri>) {
        val id = document.value?.document?.id ?: return
        viewModelScope.launch {
            _importing.value = true
            try {
                photoRepository.add(PhotoOwner.DOCUMENT, id, uris)
            } finally {
                _importing.value = false
            }
        }
    }
}

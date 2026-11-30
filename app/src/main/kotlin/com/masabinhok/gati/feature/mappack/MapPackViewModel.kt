package com.masabinhok.gati.feature.mappack

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.map.pack.InstalledPack
import com.masabinhok.gati.map.pack.MapPackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Shared by every screen that shows a map, plus the Offline map screen. */
@HiltViewModel
class MapPackViewModel @Inject constructor(
    private val manager: MapPackManager,
) : ViewModel() {
    val installed: StateFlow<InstalledPack?> = manager.installed
    val progress: StateFlow<Float?> = manager.downloadProgress.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _message = MutableStateFlow<String?>(null)
    /** Result of the last import: null = nothing to say, "" = success, else the reason. */
    val message: StateFlow<String?> = _message.asStateFlow()

    val importPath: String get() = manager.importDir.absolutePath.substringAfter("/0/")

    fun refresh() = manager.refresh()
    fun download(wifiOnly: Boolean) = manager.download(wifiOnly)
    fun cancel() = manager.cancelDownload()
    fun delete() = manager.delete()

    fun importFolder() = viewModelScope.launch { _message.value = manager.importFromFolder() ?: "" }

    /** Files picked with the system file picker: copy, then import. */
    fun importPicked(uris: List<Uri>, nameOf: (Uri) -> String?) = viewModelScope.launch {
        uris.forEach { uri -> nameOf(uri)?.let { manager.stageFromUri(uri, it) } }
        _message.value = manager.importFromFolder() ?: ""
    }
}

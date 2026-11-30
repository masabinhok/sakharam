package com.masabinhok.gati.feature.parking

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.Geo
import com.masabinhok.gati.core.data.ParkingRepository
import com.masabinhok.gati.core.data.photo.PhotoStore
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.ParkingSpot
import com.masabinhok.gati.feature.mappack.OfflineMap
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapPin
import com.masabinhok.gati.map.location.LocationSource
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.PhotoImage
import com.masabinhok.gati.ui.common.PhotoSourceSheet
import com.masabinhok.gati.ui.common.rememberPhotoSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class ParkingViewModel @Inject constructor(
    private val repository: ParkingRepository,
    private val location: LocationSource,
    private val photos: PhotoStore,
) : ViewModel() {
    val recent: StateFlow<List<ParkingSpot>> = repository.recent.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _me = MutableStateFlow<LatLng?>(null)
    val me: StateFlow<LatLng?> = _me.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun locate() = viewModelScope.launch { _me.value = location.current() }

    /** One tap: save where you are now. */
    fun parkHere() = viewModelScope.launch {
        _busy.value = true
        val here = location.current()
        if (here != null) {
            _me.value = here
            repository.park(ParkingSpot(location = here))
        }
        _busy.value = false
    }

    /** Adds a photo to the current spot (e.g. of the floor / pillar number). */
    fun addPhoto(uri: Uri) = viewModelScope.launch {
        val spot = repository.active.first() ?: return@launch
        val stored = photos.import(uri)
        repository.delete(spot.id)
        repository.park(spot.copy(id = 0, photoPath = stored.path))
    }

    fun clear() = viewModelScope.launch { repository.clear() }
}

/** Parking saver: one tap remembers where you left your scooty. */
@Composable
fun ParkingScreen(onBack: () -> Unit, onGetMap: () -> Unit, viewModel: ParkingViewModel = hiltViewModel()) {
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val me by viewModel.me.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val active = recent.firstOrNull { it.active }
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    val context = LocalContext.current
    val photoSource = rememberPhotoSource(multiple = false) { uris -> uris.firstOrNull()?.let(viewModel::addPhoto) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { haptics.confirm(); viewModel.parkHere() }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.locate() }
    val time = DateTimeFormatter.ofPattern("h:mm a")

    GatiScaffold(
        title = stringResource(R.string.parking_title),
        subtitle = active?.let { stringResource(R.string.parking_since, f.digits(it.at.atZone(ZoneId.systemDefault()).toLocalTime().format(time))) },
        onBack = onBack,
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    stringResource(R.string.parking_here), icon = Icons.Rounded.LocalParking, enabled = !busy,
                    onClick = { permission.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                )
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OfflineMap(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.2f).clip(MaterialTheme.shapes.large),
                    pins = listOfNotNull(active?.let { MapPin("p", it.location, MaterialTheme.colorScheme.primary, "P") }),
                    me = me,
                    camera = MapCamera.Fit(listOfNotNull(active?.location, me)),
                    onGetMap = onGetMap,
                )
            }
            if (active != null) {
                item {
                    GatiCard {
                        val dist = me?.let { Geo.distanceM(it, active.location) }
                        Text(
                            dist?.let { stringResource(R.string.parking_distance, f.digits("${it.toInt()} m")) } ?: stringResource(R.string.parking_saved),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        active.photoPath?.let {
                            Spacer(Modifier.height(8.dp))
                            PhotoImage(it, null, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(MaterialTheme.shapes.medium))
                        }
                        TextButton(onClick = { photoSource.showChooser = true }) { Text(stringResource(R.string.parking_add_photo)) }
                    }
                }
                item {
                    RowGroup {
                        ListRow(
                            stringResource(R.string.parking_walk), icon = Icons.Rounded.Directions,
                            onClick = {
                                val l = active.location
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "geo:${l.lat},${l.lng}?q=${l.lat},${l.lng}(Scooty)".toUri())) }
                            },
                        )
                        ListRow(stringResource(R.string.parking_found), icon = Icons.Rounded.LocalParking, onClick = { haptics.confirm(); viewModel.clear() })
                    }
                }
            } else {
                item { Text(stringResource(R.string.parking_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            val past = recent.filter { !it.active }
            if (past.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.parking_history)) }
                items(past, key = { it.id }) { p ->
                    RowGroup { ListRow(f.dual(p.at.atZone(ZoneId.systemDefault()).toLocalDate()), value = f.digits(p.at.atZone(ZoneId.systemDefault()).toLocalTime().format(time)), icon = Icons.Rounded.LocalParking) }
                }
            }
        }
    }
    PhotoSourceSheet(photoSource)
}

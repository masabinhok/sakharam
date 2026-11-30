package com.masabinhok.gati.feature.trips

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.NavEngine
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.feature.mappack.OfflineMap
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapLine
import com.masabinhok.gati.map.nav.NavigationService
import com.masabinhok.gati.map.nav.Navigator
import com.masabinhok.gati.map.nav.RideState
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class RidingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    navigator: Navigator,
    private val trips: com.masabinhok.gati.core.data.TripRepository,
) : ViewModel() {
    val state: StateFlow<RideState> = navigator.state
    private val _routeLength = kotlinx.coroutines.flow.MutableStateFlow<Double?>(null)
    /** Length of the route being started (null while loading). */
    val routeLength: StateFlow<Double?> = _routeLength

    fun loadRoute(routeId: Long) = viewModelScope.launch {
        _routeLength.value = if (routeId <= 0) 0.0 else trips.route(routeId)?.distanceM ?: 0.0
    }
    fun start(routeId: Long) = NavigationService.start(context, routeId)
    fun end() = NavigationService.stop(context)
}

/**
 * Riding mode. Built to be read at a glance on a phone mount: a huge arrow,
 * the distance to it, and the street. The screen stays on while it's open,
 * and voice keeps going with the screen off.
 */
@Composable
fun RidingScreen(
    routeId: Long,
    onClose: () -> Unit,
    onGetMap: () -> Unit,
    viewModel: RidingViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true) viewModel.start(routeId)
    }
    // Before a long ride (> 15 km): a quick "do you have your papers?" check.
    LaunchedEffect(routeId) { viewModel.loadRoute(routeId) }
    val routeLength by viewModel.routeLength.collectAsStateWithLifecycle()
    var papersChecked by rememberSaveable { mutableStateOf(false) }
    val needsCheck = routeId > 0 && s.routeId != routeId && (routeLength ?: 0.0) > 15_000 && !papersChecked
    if (needsCheck) {
        PapersCheckDialog(onDone = { papersChecked = true }, onCancel = onClose)
        return
    }
    LaunchedEffect(routeId, papersChecked, routeLength) {
        if (routeId > 0 && s.routeId != routeId && routeLength != null) {
            permissions.launch(
                buildList {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                }.toTypedArray(),
            )
        }
    }
    // Keep the screen awake while riding mode is visible.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // A long buzz on every turn prompt, felt through the mount.
    val announced = s.nav?.announcement
    LaunchedEffect(announced) { if (announced != null) haptics.longPress() }

    val nav = s.nav
    val me = s.me?.latLng
    Box(Modifier.fillMaxSize()) {
        OfflineMap(
            modifier = Modifier.fillMaxSize(),
            lines = listOf(
                MapLine("route", s.route, MaterialTheme.colorScheme.primary, 7f),
                MapLine("detour", s.detour, MaterialTheme.colorScheme.secondary, 7f),
            ),
            me = nav?.snapped?.takeIf { !nav.offRoute } ?: me,
            camera = me?.let { MapCamera.Follow(it, s.heading) } ?: MapCamera.Fit(s.route),
            onGetMap = onGetMap,
        )

        // ── Next turn, top of the screen ──
        Surface(
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.statusBarsPadding().padding(12.dp).fillMaxWidth(),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                val step = nav?.nextStep
                Icon(step?.maneuver?.icon ?: Icons.Rounded.Navigation, null, Modifier.size(88.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            s.arrived -> stringResource(R.string.ride_arrived)
                            nav == null -> stringResource(R.string.ride_waiting_gps)
                            nav.offRoute -> stringResource(R.string.ride_off_route)
                            else -> distanceText(nav.distanceToNextM, f)
                        },
                        fontSize = 40.sp, fontWeight = FontWeight.Bold, lineHeight = 44.sp,
                    )
                    step?.let {
                        Text(it.displayText(), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // ── Bottom: remaining, ETA, End ──
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(12.dp)) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(nav?.let { f.km(it.remainingM / 1000) } ?: "—", style = MaterialTheme.typography.headlineSmall)
                            Text(stringResource(R.string.ride_remaining), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val eta = nav?.let { LocalTime.now().plusSeconds((it.remainingM * s.paceSPerM.coerceIn(0.05, 0.6)).toLong()) }
                            Text(eta?.let { f.digits(it.format(DateTimeFormatter.ofPattern("h:mm a"))) } ?: "—", style = MaterialTheme.typography.headlineSmall)
                            Text(stringResource(R.string.ride_eta), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(stringResource(R.string.ride_end), icon = Icons.Rounded.Close, onClick = { haptics.confirm(); viewModel.end(); onClose() })
                }
            }
        }
        if (nav?.offRoute == true) {
            Box(Modifier.align(Alignment.Center).background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium).padding(12.dp)) {
                Text(stringResource(R.string.ride_rerouting), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

/** "300 m", "1.2 km" in big riding-mode style. */
@Composable
private fun distanceText(m: Double, f: com.masabinhok.gati.core.common.DateFormatter): String =
    NavEngine.roundDistance(m).let { r -> if (r >= 1000) f.km(r / 1000.0) else f.digits("$r m") }

/** "Carry your physical papers": tick each one before a long ride. */
@Composable
private fun PapersCheckDialog(onDone: () -> Unit, onCancel: () -> Unit) {
    val items = listOf(R.string.doc_licence, R.string.doc_bill_book, R.string.doc_insurance, R.string.check_helmet)
    val checked = remember { androidx.compose.runtime.mutableStateListOf(false, false, false, false) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.check_title)) },
        text = {
            Column {
                Text(stringResource(R.string.check_body), style = MaterialTheme.typography.bodyMedium)
                items.forEachIndexed { i, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked[i], { checked[i] = it })
                        Text(stringResource(label))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDone, enabled = checked.all { it }) { Text(stringResource(R.string.check_go)) } },
        dismissButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.check_skip)) } },
    )
}

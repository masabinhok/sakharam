package com.masabinhok.gati.feature.trips

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import com.masabinhok.gati.core.common.Geo
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.data.PlaceSearch
import com.masabinhok.gati.core.data.SearchResult
import com.masabinhok.gati.core.designsystem.component.ListRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.SecondaryButton
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.RouteEngine
import com.masabinhok.gati.feature.mappack.OfflineMap
import com.masabinhok.gati.map.DefaultCamera
import com.masabinhok.gati.map.MapCamera
import com.masabinhok.gati.map.MapLine
import com.masabinhok.gati.map.MapPin
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km

/** Plan a route by tapping the map or importing a Google Maps link. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanRouteScreen(
    onBack: () -> Unit,
    onSaved: (tripId: Long) -> Unit,
    onGetMap: () -> Unit,
    focusSearch: Boolean = false,
    viewModel: PlanRouteViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val haptics = rememberHaptics()
    val clipboard = LocalClipboardManager.current
    var linkSheet by rememberSaveable { mutableStateOf(false) }
    var saveSheet by rememberSaveable { mutableStateOf(false) }
    val pts = s.points.map { it.position }
    val pins = s.points.mapIndexed { i, p ->
        val color = when (i) { 0 -> MaterialTheme.colorScheme.secondary; s.points.lastIndex -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.outline }
        MapPin("p$i", p.position, color, if (p.isMe) stringResource(R.string.plan_my_location) else p.name.ifBlank { null })
    }
    // Picking a search result on an empty plan starts from your position, so ask once.
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { if (focusSearch) locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION) }

    Box(Modifier.fillMaxSize()) {
        OfflineMap(
            modifier = Modifier.fillMaxSize(),
            lines = listOfNotNull(s.result?.let { MapLine("route", it.line, MaterialTheme.colorScheme.primary, 6f) }),
            pins = pins,
            camera = s.result?.let { MapCamera.Fit(it.line) } ?: pts.takeIf { it.size >= 2 }?.let { MapCamera.Fit(it) } ?: DefaultCamera,
            onTap = { haptics.tick(); viewModel.tap(it) },
            onGetMap = onGetMap,
        )
        SearchPanel(
            query = s.query,
            results = s.results,
            searching = s.searching,
            here = s.here,
            autoFocus = focusSearch,
            onBack = onBack,
            onQuery = viewModel::setQuery,
            onPick = { haptics.confirm(); viewModel.pick(it) },
            modifier = Modifier.statusBarsPadding().padding(12.dp),
        )
        Surface(
            shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    when {
                        s.pendingNames.isNotEmpty() -> stringResource(R.string.plan_tap_named, s.pendingNames.first())
                        s.points.isEmpty() -> stringResource(R.string.plan_tap_start)
                        s.points.size == 1 -> stringResource(R.string.plan_tap_end)
                        else -> stringResource(R.string.plan_tap_more)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                s.linkProblem?.let {
                    Text(
                        stringResource(
                            when (it) { "offline" -> R.string.plan_link_offline; "names" -> R.string.plan_link_names; else -> R.string.plan_link_unreadable },
                        ),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                    )
                }
                s.result?.let { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip(f.km(r.distanceM / 1000), Tone.NEUTRAL)
                        StatusChip(minutes(r.durationS, f), Tone.NEUTRAL)
                        StatusChip(stringResource(R.string.route_turns_n, f.number(r.turnCount)), Tone.NEUTRAL)
                        if (r.engine == RouteEngine.FALLBACK) StatusChip(stringResource(R.string.plan_straight), Tone.ATTENTION)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SecondaryButton(stringResource(R.string.plan_link), icon = Icons.Rounded.Link, onClick = { linkSheet = true }, modifier = Modifier.weight(1f))
                    FilledTonalIconButton(onClick = viewModel::undo, enabled = s.points.isNotEmpty()) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.plan_undo))
                    }
                }
                when {
                    s.computing -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    s.result != null -> PrimaryButton(stringResource(R.string.action_save), icon = Icons.Rounded.Check, onClick = { saveSheet = true })
                    else -> PrimaryButton(stringResource(R.string.plan_route), icon = Icons.Rounded.Route, enabled = s.points.size >= 2, onClick = { haptics.confirm(); viewModel.calculate() })
                }
            }
        }
    }

    if (linkSheet) {
        var text by rememberSaveable { mutableStateOf(clipboard.getText()?.text?.takeIf { "http" in it }.orEmpty()) }
        ModalBottomSheet(onDismissRequest = { linkSheet = false }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding()) {
                Text(stringResource(R.string.plan_link), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.plan_link_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(text, { text = it }, placeholder = { Text("https://maps.app.goo.gl/…") }, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                PrimaryButton(stringResource(R.string.plan_import), enabled = text.isNotBlank(), onClick = { viewModel.importLink(text); linkSheet = false })
            }
        }
    }

    if (saveSheet) {
        var name by rememberSaveable { mutableStateOf("") }
        var useSuggested by rememberSaveable { mutableStateOf(true) }
        val defaultName = stringResource(R.string.route_default_name)
        ModalBottomSheet(onDismissRequest = { saveSheet = false }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.save_ride_title), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.route_name)) }, placeholder = { Text(defaultName) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                val suggested = s.suggested
                if (suggested != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(useSuggested, { useSuggested = true }); Text(stringResource(R.string.save_ride_add_to, suggested.name)) }
                    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(!useSuggested, { useSuggested = false }); Text(stringResource(R.string.save_ride_new_trip)) }
                }
                PrimaryButton(stringResource(R.string.action_save), icon = Icons.Rounded.Check, onClick = {
                    haptics.confirm()
                    val choice = if (suggested != null && useSuggested) TripChoice.Existing(suggested.id) else TripChoice.New("", "")
                    viewModel.save(name.trim().ifBlank { defaultName }, choice) { saveSheet = false; onSaved(it) }
                })
            }
        }
    }
}

/**
 * The search box across the top of Plan a route, with results under it.
 * Your saved places are listed first and work offline; the rest come from
 * an online search when there's internet.
 */
@Composable
private fun SearchPanel(
    query: String,
    results: List<SearchResult>,
    searching: Boolean,
    here: LatLng?,
    autoFocus: Boolean,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onPick: (SearchResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    val f = LocalDateFormatter.current
    LaunchedEffect(Unit) { if (autoFocus) focus.requestFocus() }
    Column(modifier.fillMaxWidth()) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
                TextField(
                    value = query,
                    onValueChange = onQuery,
                    placeholder = { Text(stringResource(R.string.plan_search_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    trailingIcon = {
                        when {
                            searching -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            query.isNotEmpty() -> IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.action_clear)) }
                        }
                    },
                    modifier = Modifier.weight(1f).focusRequester(focus),
                )
            }
        }
        if (results.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
            ) {
                LazyColumn(Modifier.heightIn(max = 340.dp)) {
                    items(results, key = { "${it.name}${it.position.lat}${it.position.lng}" }) { r ->
                        ListRow(
                            title = r.name,
                            // Kind of place, then how far it is from you (when we know where you are).
                            value = listOfNotNull(
                                when (r.detail) {
                                    PlaceSearch.SAVED_PLACE -> stringResource(R.string.plan_saved_place)
                                    PlaceSearch.SAVED_TRIP -> stringResource(R.string.plan_saved_trip)
                                    else -> r.detail
                                }.ifBlank { null },
                                here?.let { f.km(Geo.distanceM(it, r.position) / 1000) },
                            ).joinToString(" · "),
                            icon = if (r.saved) Icons.Rounded.Bookmark else Icons.Rounded.Place,
                            onClick = { onPick(r) },
                            trailing = null,
                        )
                    }
                }
            }
        } else if (!searching && query.trim().length >= 2) {
            Spacer(Modifier.height(8.dp))
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                Text(
                    stringResource(R.string.plan_search_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

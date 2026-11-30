package com.masabinhok.gati.feature.scooty

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.model.ScooterDefaults
import com.masabinhok.gati.ui.common.Expiry
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.label
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.kmpl
import com.masabinhok.gati.ui.common.money
import com.masabinhok.gati.core.data.isDue
import com.masabinhok.gati.feature.tracker.Tip
import com.masabinhok.gati.feature.tracker.TrackerViewModel
import com.masabinhok.gati.feature.tracker.label
import com.masabinhok.gati.ui.navigation.CostsRoute
import com.masabinhok.gati.ui.navigation.FuelLogRoute
import com.masabinhok.gati.ui.navigation.HealthRoute
import com.masabinhok.gati.ui.navigation.MileageRoute
import com.masabinhok.gati.ui.navigation.RemindersRoute
import com.masabinhok.gati.ui.navigation.ServiceRoute
import com.masabinhok.gati.ui.navigation.TipsRoute

/** The "My Scooty" tab: the scooter, its papers, and (soon) its logs. */
@Composable
fun ScootyScreen(
    onOpenProfile: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenPapers: () -> Unit,
    onOpenShareCard: () -> Unit,
    onOpenTracker: (Any) -> Unit,
    viewModel: ScootyViewModel = hiltViewModel(),
    tracker: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val t by tracker.state.collectAsStateWithLifecycle()
    val vehicle = state.vehicle
    val formatter = LocalDateFormatter.current

    GatiScaffold(
        title = vehicle?.nickname ?: stringResource(R.string.tab_scooty),
        subtitle = listOfNotNull(vehicle?.model, vehicle?.plate?.takeIf { it.isNotBlank() }).joinToString(" · "),
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            item(key = "cover") {
                GatiCard(onClick = onOpenProfile, contentPadding = PaddingValues(0.dp)) {
                    CoverPhotoCard(
                        cover = state.cover,
                        title = vehicle?.nickname.orEmpty(),
                        subtitle = vehicle?.colour.orEmpty(),
                    )
                }
            }

            item(key = "mine") {
                SectionHeader(stringResource(R.string.scooty_section_mine))
                val urgent = state.documents.map { Expiry.of(it.document.expiresOn) }.minByOrNull { it.urgency }
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.profile_title),
                        value = vehicle?.plate?.ifBlank { null } ?: stringResource(R.string.profile_add_details),
                        icon = Icons.Rounded.Badge,
                        onClick = onOpenProfile,
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.gallery_title),
                        value = pluralStringResource(R.plurals.photo_count, state.photos.size, formatter.number(state.photos.size)),
                        icon = Icons.Rounded.PhotoLibrary,
                        onClick = onOpenGallery,
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.papers_title),
                        value = stringResource(R.string.papers_subtitle),
                        icon = Icons.Rounded.Description,
                        onClick = onOpenPapers,
                        trailing = urgent?.takeIf { it != Expiry.Unknown }?.let { { StatusChip(it.label(), it.tone) } },
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.share_card_title),
                        value = stringResource(R.string.share_card_row_value),
                        icon = Icons.Rounded.Share,
                        onClick = onOpenShareCard,
                    )
                }
            }

            item(key = "tracker") {
                SectionHeader(stringResource(R.string.scooty_section_tracker))
                val dueCount = t.reminders.count { it.isDue(t.currentKm) }
                val last = t.services.firstOrNull()
                RowGroup {
                    ListRow(stringResource(R.string.feature_fuel), value = stringResource(R.string.scooty_fuel_value, formatter.money(t.fuelThisMonthPaisa)), icon = Icons.Rounded.LocalGasStation, onClick = { onOpenTracker(FuelLogRoute) })
                    RowDivider()
                    ListRow(stringResource(R.string.feature_mileage), value = t.averageKmpl?.let(formatter::kmpl) ?: stringResource(R.string.mileage_need_two), icon = Icons.Rounded.Insights, onClick = { onOpenTracker(MileageRoute) })
                    RowDivider()
                    ListRow(stringResource(R.string.feature_costs), value = formatter.money(t.costs?.totalPaisa ?: 0), icon = Icons.Rounded.Payments, onClick = { onOpenTracker(CostsRoute) })
                    RowDivider()
                    ListRow(
                        stringResource(R.string.feature_health),
                        value = if (t.partsNeedingCare.isEmpty()) stringResource(R.string.home_parts_ok) else t.partsNeedingCare.map { it.part.label() }.joinToString(", "),
                        icon = Icons.Rounded.Favorite,
                        onClick = { onOpenTracker(HealthRoute) },
                    )
                    RowDivider()
                    ListRow(stringResource(R.string.feature_service), value = last?.let { "${formatter.bs(it.date)} · ${formatter.km(it.odometerKm)}" } ?: stringResource(R.string.service_none_yet), icon = Icons.Rounded.Build, onClick = { onOpenTracker(ServiceRoute) })
                    RowDivider()
                    ListRow(
                        stringResource(R.string.feature_reminders),
                        value = stringResource(R.string.scooty_reminders_value, formatter.number(t.reminders.count { it.enabled })),
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = { onOpenTracker(RemindersRoute) },
                        trailing = if (dueCount > 0) ({ StatusChip(stringResource(R.string.reminders_due), Tone.BAD) }) else null,
                    )
                    RowDivider()
                    ListRow(stringResource(R.string.feature_tips), value = stringResource(R.string.tips_subtitle, Tip.entries.count { it.id in t.tipsRead }, Tip.entries.size), icon = Icons.Rounded.Lightbulb, onClick = { onOpenTracker(TipsRoute) })
                }
            }

            item(key = "specs") {
                SectionHeader(stringResource(R.string.scooty_section_specs))
                RowGroup {
                    ScooterDefaults.specs.forEachIndexed { index, spec ->
                        if (index > 0) RowDivider()
                        ListRow(title = stringResource(spec.key.label()), value = spec.value)
                    }
                }
            }
        }
    }
}

private fun ScooterDefaults.SpecKey.label(): Int = when (this) {
    ScooterDefaults.SpecKey.ENGINE -> R.string.spec_engine
    ScooterDefaults.SpecKey.TRANSMISSION -> R.string.spec_transmission
    ScooterDefaults.SpecKey.STARTING -> R.string.spec_starting
    ScooterDefaults.SpecKey.TANK -> R.string.spec_tank
    ScooterDefaults.SpecKey.MILEAGE -> R.string.spec_mileage
    ScooterDefaults.SpecKey.BRAKES -> R.string.spec_brakes
    ScooterDefaults.SpecKey.TYRES -> R.string.spec_tyres
    ScooterDefaults.SpecKey.WEIGHT -> R.string.spec_weight
}

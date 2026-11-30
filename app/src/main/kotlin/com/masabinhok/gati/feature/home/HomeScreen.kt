package com.masabinhok.gati.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.data.isDue
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.motion.pressScale
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.feature.papers.label
import com.masabinhok.gati.feature.scooty.CoverPhotoCard
import com.masabinhok.gati.feature.scooty.ScootyViewModel
import com.masabinhok.gati.feature.tracker.StatCard
import com.masabinhok.gati.feature.tracker.StatRow
import com.masabinhok.gati.feature.tracker.TrackerViewModel
import com.masabinhok.gati.feature.tracker.label
import com.masabinhok.gati.feature.trips.minutes
import com.masabinhok.gati.ui.common.Expiry
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.kmpl
import com.masabinhok.gati.ui.common.label
import com.masabinhok.gati.ui.common.money
import java.time.LocalDate
import java.time.LocalTime

/** Everything Home can open. Grouped so the screen's signature stays readable. */
class HomeActions(
    val planRoute: () -> Unit,
    val ride: () -> Unit,
    val startDaily: (routeId: Long) -> Unit,
    val record: () -> Unit,
    val logFuel: () -> Unit,
    val park: () -> Unit,
    val papers: () -> Unit,
    val places: () -> Unit,
    val health: () -> Unit,
    val stats: () -> Unit,
    val profile: () -> Unit,
    val fuel: () -> Unit,
    val mileage: () -> Unit,
    val reminders: () -> Unit,
    val trip: (Long) -> Unit,
)

/**
 * Home, Pathao-style: a greeting, a big "Where to?" bar, a grid of services,
 * then today's cards (daily trip, your scooter, fuel and mileage, weather,
 * things that need attention).
 */
@Composable
fun HomeScreen(
    actions: HomeActions,
    viewModel: ScootyViewModel = hiltViewModel(),
    tracker: TrackerViewModel = hiltViewModel(),
    dailyViewModel: DailyTripViewModel = hiltViewModel(),
    weatherViewModel: WeatherViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val t by tracker.state.collectAsStateWithLifecycle()
    val daily by dailyViewModel.daily.collectAsStateWithLifecycle()
    val weather by weatherViewModel.now.collectAsStateWithLifecycle()
    val formatter = LocalDateFormatter.current
    val today = remember { LocalDate.now() }

    GatiScaffold(
        title = stringResource(greetingFor(LocalTime.now())),
        subtitle = formatter.dual(today),
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item(key = "search") { WhereToBar(onClick = actions.planRoute) }

            item(key = "services") {
                ServiceGrid(
                    listOf(
                        Service(R.string.svc_ride, Icons.Rounded.Navigation, Color(0xFF0F8B8D), Color(0xFFDDF3F2)) {
                            daily?.let { actions.startDaily(it.route.id) } ?: actions.ride()
                        },
                        Service(R.string.svc_record, Icons.Rounded.FiberManualRecord, Color(0xFFD9564F), Color(0xFFFDE6E4), actions.record),
                        Service(R.string.svc_fuel, Icons.Rounded.LocalGasStation, Color(0xFFE29A1E), Color(0xFFFFF0D6), actions.logFuel),
                        Service(R.string.svc_park, Icons.Rounded.LocalParking, Color(0xFF2563EB), Color(0xFFE1EAFE), actions.park),
                        Service(R.string.svc_papers, Icons.Rounded.Description, Color(0xFF7C4DCC), Color(0xFFEDE4FB), actions.papers),
                        Service(R.string.svc_places, Icons.Rounded.Explore, Color(0xFF1E9E61), Color(0xFFDDF5E8), actions.places),
                        Service(R.string.svc_health, Icons.Rounded.Favorite, Color(0xFFE0457B), Color(0xFFFCE3EC), actions.health),
                        Service(R.string.svc_stats, Icons.Rounded.EmojiEvents, Color(0xFF0E7490), Color(0xFFDCF1F7), actions.stats),
                    ),
                )
            }

            daily?.let { d ->
                item(key = "daily") {
                    GatiCard(onClick = { actions.trip(d.trip.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.home_daily), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(d.trip.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    stringResource(R.string.home_daily_usual, minutes(d.usualS, formatter)),
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            PrimaryButton(stringResource(R.string.home_daily_start), onClick = { actions.startDaily(d.route.id) }, icon = Icons.Rounded.Navigation, modifier = Modifier.width(124.dp))
                        }
                    }
                }
            }

            item(key = "scooter") {
                val vehicle = state.vehicle
                GatiCard(onClick = actions.profile, contentPadding = PaddingValues(0.dp)) {
                    CoverPhotoCard(
                        cover = state.cover,
                        title = vehicle?.nickname.orEmpty(),
                        subtitle = listOfNotNull(vehicle?.model?.takeIf { it.isNotBlank() }, vehicle?.plate?.takeIf { it.isNotBlank() }).joinToString(" · "),
                        aspectRatio = 2.2f,
                    )
                }
            }

            item(key = "stats") {
                StatRow {
                    StatCard(formatter.money(t.fuelThisMonthPaisa), stringResource(R.string.fuel_this_month), Modifier.weight(1f), onClick = actions.fuel)
                    StatCard(
                        t.averageKmpl?.let(formatter::kmpl) ?: "—",
                        stringResource(R.string.mileage_average),
                        Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.primary,
                        onClick = actions.mileage,
                    )
                }
            }

            weather?.let { w ->
                item(key = "weather") {
                    val wet = w.isWet || w.rainChancePct >= 60
                    GatiCard(color = if (wet) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainer) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (wet) Icons.Rounded.Umbrella else Icons.Rounded.WbSunny, null, tint = if (wet) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(formatter.digits("${w.temperatureC.toInt()}° · ") + stringResource(R.string.weather_rain_chance, formatter.number(w.rainChancePct)), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    stringResource(when { w.isStorm -> R.string.weather_storm; wet -> R.string.weather_wet; else -> R.string.weather_good }),
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (t.mileageAlert) {
                item(key = "alert") {
                    GatiCard(onClick = actions.mileage, color = MaterialTheme.colorScheme.errorContainer) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.AutoMirrored.Rounded.TrendingDown, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.mileage_alert), color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            item(key = "attention") {
                val dueReminders = t.reminders.filter { it.isDue(t.currentKm) }
                val urgent = state.documents.map { it to Expiry.of(it.document.expiresOn) }.minByOrNull { it.second.urgency }
                val worn = t.partsNeedingCare
                SectionHeader(stringResource(R.string.home_attention))
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.papers_title),
                        value = when {
                            urgent == null || urgent.second == Expiry.Unknown -> stringResource(R.string.home_papers_add)
                            urgent.second is Expiry.Valid -> stringResource(R.string.home_papers_all_good)
                            else -> stringResource(R.string.home_papers_attention, urgent.first.document.type.label())
                        },
                        icon = Icons.Rounded.Description,
                        onClick = actions.papers,
                        trailing = urgent?.second?.takeIf { it != Expiry.Unknown }?.let { { StatusChip(it.label(), it.tone) } },
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.feature_reminders),
                        value = dueReminders.firstOrNull()?.label() ?: stringResource(R.string.home_nothing_due),
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = if (dueReminders.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        onClick = actions.reminders,
                        trailing = if (dueReminders.isNotEmpty()) ({ StatusChip(formatter.number(dueReminders.size), Tone.BAD) }) else null,
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.feature_health),
                        value = if (worn.isEmpty()) stringResource(R.string.home_parts_ok) else worn.map { it.part.label() }.joinToString(", "),
                        icon = Icons.Rounded.Favorite,
                        iconTint = if (worn.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        onClick = actions.health,
                    )
                }
            }
        }
    }
}

/** The big "Where to?" bar: the first thing on Home, like a ride app. */
@Composable
private fun WhereToBar(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().pressScale(interaction),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(stringResource(R.string.home_where_to), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.home_where_to_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One tile in the service grid. [tint]/[background] are a strong and a pastel colour. */
private class Service(val label: Int, val icon: ImageVector, val tint: Color, val background: Color, val onClick: () -> Unit)

/** 4 × 2 grid of colourful service tiles. */
@Composable
private fun ServiceGrid(services: List<Service>) {
    val haptics = rememberHaptics()
    val dark = MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue < 1.5f }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        services.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { s ->
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        Modifier.weight(1f).pressScale(interaction),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            onClick = { haptics.tick(); s.onClick() },
                            shape = MaterialTheme.shapes.large,
                            // In dark mode the pastel would glare; use a tinted dark tile instead.
                            color = if (dark) s.tint.copy(alpha = 0.18f) else s.background,
                            interactionSource = interaction,
                            modifier = Modifier.fillMaxWidth().height(62.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(s.icon, null, tint = s.tint, modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(s.label),
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun greetingFor(time: LocalTime): Int = when (time.hour) {
    in 4..11 -> R.string.greeting_morning
    in 12..16 -> R.string.greeting_afternoon
    else -> R.string.greeting_evening
}

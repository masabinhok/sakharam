package com.masabinhok.gati.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.Achievements
import com.masabinhok.gati.core.common.Badge
import com.masabinhok.gati.core.common.BadgeStatus
import com.masabinhok.gati.core.common.BsDate
import com.masabinhok.gati.core.common.RideHistory
import com.masabinhok.gati.core.common.YearRecap
import com.masabinhok.gati.core.data.DocumentRepository
import com.masabinhok.gati.core.data.FuelRepository
import com.masabinhok.gati.core.data.PlaceRepository
import com.masabinhok.gati.core.data.TripRepository
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.theme.StatNumberStyle
import com.masabinhok.gati.feature.tracker.StatCard
import com.masabinhok.gati.feature.tracker.StatRow
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.kmpl
import com.masabinhok.gati.ui.common.litres
import com.masabinhok.gati.ui.common.money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(
    trips: TripRepository, fuel: FuelRepository, places: PlaceRepository, documents: DocumentRepository,
) : ViewModel() {
    data class State(val recap: YearRecap, val badges: List<BadgeStatus>)

    val state: StateFlow<State?> = combine(trips.rides, fuel.entries, places.places, documents.documents, trips.trips) { r, f, p, d, t ->
        val history = RideHistory(r, f, p, d.map { it.document }, t.size)
        State(Achievements.recap(history, BsDate.fromLocalDate(LocalDate.now()).year), Achievements.badges(history))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** Me → Year in review: your BS year in numbers, and the badges you've earned. */
@Composable
fun StatsScreen(onBack: () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val state = s ?: return
    val r = state.recap
    GatiScaffold(title = stringResource(R.string.stats_title), subtitle = stringResource(R.string.stats_year, f.number(r.bsYear)), onBack = onBack) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GatiCard(color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(stringResource(R.string.stats_distance), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
                    Text(f.km(r.distanceM / 1000), style = StatNumberStyle.copy(fontSize = 44.sp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        stringResource(R.string.stats_rides_line, f.number(r.rides), f.number(r.movingTimeS / 3600), f.km(r.longestRideM / 1000)),
                        color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            item {
                StatRow {
                    StatCard(f.money(r.fuelPaisa), stringResource(R.string.stats_fuel), Modifier.weight(1f))
                    StatCard(f.litres(r.litres), stringResource(R.string.stats_litres), Modifier.weight(1f))
                }
            }
            item {
                StatRow {
                    StatCard(r.averageKmpl?.let(f::kmpl) ?: "—", stringResource(R.string.mileage_average), Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                    StatCard(f.number(r.placesVisited), stringResource(R.string.stats_places), Modifier.weight(1f))
                }
            }
            r.busiestBsMonth?.let { m ->
                item { GatiCard { Text(stringResource(R.string.stats_busiest, f.monthName(m)), style = MaterialTheme.typography.titleMedium) } }
            }
            item { SectionHeader(stringResource(R.string.stats_badges, f.number(state.badges.count { it.earned }), f.number(state.badges.size))) }
            state.badges.chunked(2).forEachIndexed { i, row ->
                item(key = "b$i") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { b -> BadgeCard(b, Modifier.weight(1f)) }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeCard(b: BadgeStatus, modifier: Modifier) {
    GatiCard(modifier) {
        Column(Modifier.fillMaxWidth().alpha(if (b.earned) 1f else 0.55f), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = if (b.earned) 0.2f else 0.06f)), contentAlignment = Alignment.Center) {
                Text(b.badge.emoji, fontSize = 28.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(b.badge.title(), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text(b.badge.hint(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (!b.earned) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { b.progress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
            }
        }
    }
}

@Composable
private fun Badge.title(): String = stringResource(
    when (this) {
        Badge.FIRST_RIDE -> R.string.badge_first_ride; Badge.HUNDRED_KM -> R.string.badge_100km; Badge.THOUSAND_KM -> R.string.badge_1000km
        Badge.FIRST_FILL -> R.string.badge_first_fill; Badge.TEN_FILLS -> R.string.badge_ten_fills; Badge.EFFICIENT -> R.string.badge_efficient
        Badge.EXPLORER -> R.string.badge_explorer; Badge.BUCKET_DONE -> R.string.badge_bucket; Badge.PAPERS_READY -> R.string.badge_papers
        Badge.EARLY_BIRD -> R.string.badge_early
    },
)

@Composable
private fun Badge.hint(): String = stringResource(
    when (this) {
        Badge.FIRST_RIDE -> R.string.badge_first_ride_hint; Badge.HUNDRED_KM -> R.string.badge_100km_hint; Badge.THOUSAND_KM -> R.string.badge_1000km_hint
        Badge.FIRST_FILL -> R.string.badge_first_fill_hint; Badge.TEN_FILLS -> R.string.badge_ten_fills_hint; Badge.EFFICIENT -> R.string.badge_efficient_hint
        Badge.EXPLORER -> R.string.badge_explorer_hint; Badge.BUCKET_DONE -> R.string.badge_bucket_hint; Badge.PAPERS_READY -> R.string.badge_papers_hint
        Badge.EARLY_BIRD -> R.string.badge_early_hint
    },
)

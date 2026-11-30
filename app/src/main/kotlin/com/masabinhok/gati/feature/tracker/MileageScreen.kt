package com.masabinhok.gati.feature.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.EmptyState
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.LineChart
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.model.ScooterDefaults
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.kmpl
import com.masabinhok.gati.ui.common.litres
import java.time.ZoneId

/** Real-world km/l from full-tank pairs, with a trend chart and a drop alert. */
@Composable
fun MileageScreen(
    onBack: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val f = LocalDateFormatter.current
    val points = state.mileage
    fun dateOf(i: Int) = points[i].at.atZone(ZoneId.systemDefault()).toLocalDate()

    GatiScaffold(
        title = stringResource(R.string.feature_mileage),
        subtitle = stringResource(R.string.mileage_subtitle),
        onBack = onBack,
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (points.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Insights,
                        title = stringResource(R.string.mileage_empty_title),
                        body = stringResource(R.string.mileage_empty_body),
                    )
                }
                return@LazyColumn
            }
            item(key = "stats") {
                StatRow {
                    StatCard(state.averageKmpl?.let(f::kmpl) ?: "—", stringResource(R.string.mileage_average), Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                    StatCard(state.latestKmpl?.let(f::kmpl) ?: "—", stringResource(R.string.mileage_latest), Modifier.weight(1f))
                }
            }
            if (state.mileageAlert) {
                item(key = "alert") {
                    GatiCard(color = MaterialTheme.colorScheme.errorContainer) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.AutoMirrored.Rounded.TrendingDown, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.mileage_alert), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (points.size >= 2) {
                item(key = "chart") {
                    GatiCard {
                        Text(stringResource(R.string.mileage_trend), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.mileage_claimed_line, f.kmpl(ScooterDefaults.CLAIMED_KMPL)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.height(12.dp))
                        LineChart(
                            values = points.map { it.kmPerLitre.toFloat() },
                            reference = ScooterDefaults.CLAIMED_KMPL.toFloat(),
                            startLabel = f.bs(dateOf(0)),
                            endLabel = f.bs(dateOf(points.lastIndex)),
                        )
                    }
                }
            }
            item(key = "header") { SectionHeader(stringResource(R.string.mileage_stretches)) }
            items(points.reversed(), key = { it.at.toEpochMilli() }) { p ->
                RowGroup(Modifier.padding(bottom = 8.dp)) {
                    ListRow(
                        title = f.kmpl(p.kmPerLitre),
                        value = "${f.bs(p.at.atZone(ZoneId.systemDefault()).toLocalDate())} · ${f.km(p.km)} · ${f.litres(p.litres)}",
                        icon = Icons.Rounded.Insights,
                    )
                }
            }
        }
    }
}

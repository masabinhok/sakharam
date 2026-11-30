package com.masabinhok.gati.feature.trips

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.EmptyState
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.ui.common.LocalDateFormatter
import java.time.ZoneId
import java.util.Locale

/**
 * Map mistakes you reported. Share one to open an OpenStreetMap note at that
 * spot, so local mappers can fix it, and the next map pack gets better for everyone.
 */
@Composable
fun MapReportsScreen(onBack: () -> Unit, viewModel: TripsViewModel = hiltViewModel()) {
    val reports by viewModel.mapErrors.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val f = LocalDateFormatter.current
    GatiScaffold(title = stringResource(R.string.reports_title), subtitle = stringResource(R.string.reports_subtitle), onBack = onBack) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (reports.isEmpty()) item { EmptyState(Icons.Rounded.ReportProblem, stringResource(R.string.reports_empty_title), stringResource(R.string.reports_empty_body)) }
            items(reports, key = { it.id }) { r ->
                val typeLabel = r.type.label()
                RowGroup {
                    ListRow(
                        title = typeLabel,
                        value = listOf(f.bs(r.at.atZone(ZoneId.systemDefault()).toLocalDate()), r.note).filter { it.isNotBlank() }.joinToString(" · "),
                        icon = Icons.Rounded.ReportProblem,
                        trailing = {
                            IconButton(onClick = {
                                val link = String.format(Locale.US, "https://www.openstreetmap.org/note/new#map=19/%.6f/%.6f", r.location.lat, r.location.lng)
                                val text = "$typeLabel: ${r.note}\n$link"
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                            }) { Icon(Icons.Rounded.Share, stringResource(R.string.action_share)) }
                            IconButton(onClick = { viewModel.deleteMapError(r.id) }) { Icon(Icons.Rounded.Close, stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.outline) }
                        },
                    )
                }
            }
        }
    }
}

package com.masabinhok.gati.feature.mappack

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.ui.common.LocalDateFormatter
import java.util.Locale

/** Me → Offline map: what's installed, download it, import it, or delete it. */
@Composable
fun MapPackScreen(onBack: () -> Unit, viewModel: MapPackViewModel = hiltViewModel()) {
    val pack by viewModel.installed.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val f = LocalDateFormatter.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) viewModel.importPicked(uris) { uri -> displayName(context, uri) }
    }

    GatiScaffold(title = stringResource(R.string.mappack_title), subtitle = stringResource(R.string.mappack_subtitle), onBack = onBack) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GatiCard {
                    val p = pack
                    Text(
                        if (p != null) stringResource(R.string.mappack_installed, p.version) else stringResource(R.string.mappack_missing_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (p != null) {
                        Text(
                            f.digits(String.format(Locale.US, "%.0f MB", p.sizeBytes / 1_048_576.0)) +
                                (p.osmDate.takeIf { it.isNotBlank() }?.let { " · OSM " + it.take(10) } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    progress?.let {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { it })
                        Text(f.digits("${(it * 100).toInt()}%"), style = MaterialTheme.typography.bodySmall)
                    }
                    message?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (it.isEmpty()) stringResource(R.string.mappack_import_ok) else stringResource(R.string.mappack_import_failed, it),
                            color = if (it.isEmpty()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item {
                SectionHeader(stringResource(R.string.mappack_get))
                RowGroup {
                    ListRow(stringResource(R.string.mappack_download_wifi), value = stringResource(R.string.mappack_download_wifi_hint), icon = Icons.Rounded.CloudDownload, onClick = { viewModel.download(true) })
                    RowDivider()
                    ListRow(stringResource(R.string.mappack_download_now), value = stringResource(R.string.mappack_download_now_hint), icon = Icons.Rounded.Map, onClick = { viewModel.download(false) })
                    RowDivider()
                    ListRow(stringResource(R.string.mappack_import_files), value = stringResource(R.string.mappack_import_files_hint), icon = Icons.Rounded.FolderOpen, onClick = { picker.launch(arrayOf("*/*")) })
                    RowDivider()
                    ListRow(stringResource(R.string.mappack_import_folder), value = viewModel.importPath, icon = Icons.Rounded.Usb, onClick = viewModel::importFolder)
                }
            }
            if (pack != null) {
                item {
                    RowGroup {
                        ListRow(stringResource(R.string.mappack_delete), icon = Icons.Rounded.Delete, iconTint = MaterialTheme.colorScheme.error, onClick = viewModel::delete)
                    }
                }
            }
            item {
                Text(stringResource(R.string.mappack_attribution), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun displayName(context: android.content.Context, uri: Uri): String? =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }

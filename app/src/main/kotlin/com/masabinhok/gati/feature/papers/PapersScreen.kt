package com.masabinhok.gati.feature.papers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.StatusChip
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.model.DocumentType
import com.masabinhok.gati.core.model.DocumentWithPhotos
import com.masabinhok.gati.ui.common.Expiry
import com.masabinhok.gati.ui.common.PhotoImage
import com.masabinhok.gati.ui.common.label

/** Your four papers at a glance, each with its expiry status. */
@Composable
fun PapersScreen(
    onBack: () -> Unit,
    onOpenPaper: (DocumentType) -> Unit,
    viewModel: PapersViewModel = hiltViewModel(),
) {
    val documents by viewModel.documents.collectAsStateWithLifecycle()

    GatiScaffold(
        title = stringResource(R.string.papers_title),
        subtitle = stringResource(R.string.papers_subtitle),
        onBack = onBack,
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "disclaimer") { DisclaimerCard() }
            items(documents.orEmpty(), key = { it.document.type }) { doc ->
                PaperCard(doc, onClick = { onOpenPaper(doc.document.type) })
            }
        }
    }
}

@Composable
fun DisclaimerCard(modifier: Modifier = Modifier) {
    GatiCard(modifier = modifier, color = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.papers_disclaimer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun PaperCard(doc: DocumentWithPhotos, onClick: () -> Unit) {
    val type = doc.document.type
    val expiry = Expiry.of(doc.document.expiresOn)
    GatiCard(onClick = onClick, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // First photo as a thumbnail, or the paper's icon.
            Box(
                Modifier.size(64.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                val thumb = doc.photos.firstOrNull()
                if (thumb != null) {
                    PhotoImage(thumb.thumbnailPath, contentDescription = null, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(type.icon, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(type.label(), style = MaterialTheme.typography.titleMedium)
                Text(
                    doc.document.number.ifBlank { stringResource(R.string.papers_not_added) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                StatusChip(expiry.label(), expiry.tone)
            }
        }
    }
}

package com.masabinhok.gati.feature.scooty

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.PhotoImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Makes a pretty card of your scooter and shares it as an image.
 * Chassis and engine numbers are never included; the plate is optional.
 */
@Composable
fun ShareCardScreen(
    onBack: () -> Unit,
    viewModel: ScootyViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var showPlate by rememberSaveable { mutableStateOf(false) }
    // A graphics layer records what the card draws, so we can turn it into a bitmap.
    val cardLayer = rememberGraphicsLayer()
    val shareTitle = stringResource(R.string.share_card_title)

    GatiScaffold(
        title = stringResource(R.string.share_card_title),
        subtitle = stringResource(R.string.share_card_subtitle),
        onBack = onBack,
        bottomBar = {
            BottomActionBar {
            PrimaryButton(
                text = stringResource(R.string.action_share),
                icon = Icons.Rounded.Share,
                                onClick = {
                    haptics.confirm()
                    scope.launch {
                        val bitmap = cardLayer.toImageBitmap().asAndroidBitmap()
                        shareBitmap(context, bitmap, shareTitle)
                    }
                },
            )
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item(key = "card") {
                ProfileCard(
                    state = state,
                    showPlate = showPlate,
                    modifier = Modifier.drawWithContent {
                        cardLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(cardLayer)
                    },
                )
            }
            item(key = "options") {
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.share_card_show_plate),
                        icon = Icons.Rounded.Pin,
                        onClick = { showPlate = !showPlate; haptics.toggle(showPlate) },
                        trailing = { Switch(checked = showPlate, onCheckedChange = null) },
                    )
                }
            }
        }
    }
}

/** The card itself. Fixed teal colours so it looks the same whatever the app theme. */
@Composable
private fun ProfileCard(state: ScootyUiState, showPlate: Boolean, modifier: Modifier = Modifier) {
    val vehicle = state.vehicle ?: return
    val formatter = LocalDateFormatter.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0F8B8D), Color(0xFF0A4F50)))),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
            // allowHardware=false: hardware bitmaps can't be copied into the shared image.
            PhotoImage(state.cover?.path, contentDescription = null, modifier = Modifier.fillMaxSize(), allowHardware = false)
        }
        Column(Modifier.padding(24.dp)) {
            Text(vehicle.nickname, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text("${vehicle.model} · ${vehicle.colour}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD5F1F0))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                vehicle.purchaseDate?.let {
                    CardFact(stringResource(R.string.share_card_riding_since), formatter.bsMonthYear(it), Color.White)
                }
                if (showPlate && vehicle.plate.isNotBlank()) {
                    CardFact(stringResource(R.string.field_plate), vehicle.plate, Color.White)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

@Composable
private fun CardFact(label: String, value: String, accent: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xFFD5F1F0))
        Text(value, style = MaterialTheme.typography.titleMedium, color = accent)
    }
}

/** Saves the bitmap to the cache and opens Android's share sheet. */
private suspend fun shareBitmap(context: Context, bitmap: Bitmap, title: String) {
    val file = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        File(dir, "gati-card.png").also { f -> f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, title))
}

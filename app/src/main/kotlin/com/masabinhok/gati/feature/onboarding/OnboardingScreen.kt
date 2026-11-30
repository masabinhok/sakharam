package com.masabinhok.gati.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.motion.GatiMotion
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.ScooterDefaults
import com.masabinhok.gati.feature.me.AppLanguages
import com.masabinhok.gati.feature.me.Battery
import com.masabinhok.gati.feature.me.BatteryStatusCard
import com.masabinhok.gati.feature.me.LanguageOption
import com.masabinhok.gati.feature.me.rememberBatteryUnrestricted
import com.masabinhok.gati.ui.common.PhotoImage
import kotlinx.coroutines.launch

private const val PAGES = 4

/**
 * First-run setup in four short pages:
 * 1. Welcome + language   2. Your scooter   3. Battery   4. Ready
 * The big button stays at the bottom, within thumb reach.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onRestore: () -> Unit = {},
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val defaultNickname = stringResource(R.string.onboarding_default_nickname)
    val last = pager.currentPage == PAGES - 1

    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        HorizontalPager(
            state = pager,
            userScrollEnabled = false, // move on with the button only
            modifier = Modifier.weight(1f),
        ) { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                when (page) {
                    0 -> WelcomePage(viewModel.defaultCover, onRestore)
                    1 -> ScooterPage(viewModel)
                    2 -> BatteryPage()
                    else -> ReadyPage()
                }
            }
        }

        PageDots(current = pager.currentPage, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = stringResource(if (last) R.string.onboarding_start else R.string.action_next),
            icon = if (last) null else Icons.AutoMirrored.Rounded.ArrowForward,
            modifier = Modifier.padding(horizontal = 24.dp),
            onClick = {
                if (last) {
                    haptics.confirm()
                    viewModel.finish(defaultNickname, onFinished)
                } else {
                    haptics.tick()
                    scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                }
            },
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ColumnScope.WelcomePage(cover: String?, onRestore: () -> Unit) {
    PhotoImage(
        path = cover,
        contentDescription = null,
        modifier = Modifier.fillMaxWidth().aspectRatio(1.1f).clip(MaterialTheme.shapes.extraLarge),
    )
    Spacer(Modifier.height(28.dp))
    Text(stringResource(R.string.onboarding_welcome_title), style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.onboarding_welcome_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(24.dp))
    Text(stringResource(R.string.setting_language), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    val current = AppLanguages.current()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LanguageChoice("English", selected = current != LanguageOption.NEPALI, modifier = Modifier.weight(1f)) {
            AppLanguages.set(LanguageOption.ENGLISH)
        }
        LanguageChoice("नेपाली", selected = current == LanguageOption.NEPALI, modifier = Modifier.weight(1f)) {
            AppLanguages.set(LanguageOption.NEPALI)
        }
    }
    // New phone or reinstall? Bring everything back from a backup instead of starting fresh.
    TextButton(onClick = onRestore, modifier = Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.onboarding_restore)) }
}

@Composable
private fun LanguageChoice(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier
            .height(56.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer)
            .border(2.dp, color, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ColumnScope.ScooterPage(viewModel: OnboardingViewModel) {
    val nickname by viewModel.nickname.collectAsStateWithLifecycle()
    val plate by viewModel.plate.collectAsStateWithLifecycle()

    Text(stringResource(R.string.onboarding_scooter_title), style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(8.dp))
    Text(
        ScooterDefaults.MODEL,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(24.dp))
    OutlinedTextField(
        value = nickname,
        onValueChange = viewModel::setNickname,
        label = { Text(stringResource(R.string.field_nickname)) },
        placeholder = { Text(stringResource(R.string.onboarding_default_nickname)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = plate,
        onValueChange = viewModel::setPlate,
        label = { Text(stringResource(R.string.field_plate)) },
        placeholder = { Text(stringResource(R.string.onboarding_plate_hint)) },
        supportingText = { Text(stringResource(R.string.onboarding_optional)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.BatteryPage() {
    val context = LocalContext.current
    val unrestricted = rememberBatteryUnrestricted()
    Text(stringResource(R.string.onboarding_battery_title), style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.onboarding_battery_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(20.dp))
    BatteryStatusCard(unrestricted)
    if (!unrestricted) {
        TextButton(onClick = { Battery.requestUnrestricted(context) }, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.battery_allow))
        }
    }
}

@Composable
private fun ColumnScope.ReadyPage() {
    Box(
        Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(36.dp))
    }
    Spacer(Modifier.height(20.dp))
    Text(stringResource(R.string.onboarding_ready_title), style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.onboarding_ready_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Small dots showing which page you're on; the current one stretches into a pill. */
@Composable
private fun PageDots(current: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(PAGES) { index ->
            val width by animateDpAsState(if (index == current) 22.dp else 8.dp, GatiMotion.snappy(), label = "dot")
            Box(
                Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (index == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
            )
        }
    }
}

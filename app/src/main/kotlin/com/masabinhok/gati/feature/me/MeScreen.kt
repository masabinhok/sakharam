package com.masabinhok.gati.feature.me

import android.content.Intent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.masabinhok.gati.BuildConfig
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.SectionHeader
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.model.ThemeMode
import com.masabinhok.gati.core.model.UserSettings
import com.masabinhok.gati.ui.common.ChoiceSheet

private const val REPO_URL = "https://github.com/masabinhok/sakharam"

/** The Me tab: settings and info about the app. */
@Composable
fun MeScreen(
    settings: UserSettings,
    onOpenBatteryGuide: () -> Unit,
    onOpenMapPack: () -> Unit = {},
    onOpenMapReports: () -> Unit = {},
    onOpenParking: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    viewModel: MeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val unrestricted = rememberBatteryUnrestricted()
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val language = AppLanguages.current()

    GatiScaffold(title = stringResource(R.string.tab_me), subtitle = stringResource(R.string.me_subtitle)) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding)) {
            item(key = "mine") {
                SectionHeader(stringResource(R.string.me_section_mine))
                RowGroup {
                    ListRow(stringResource(R.string.stats_title), value = stringResource(R.string.stats_row_hint), icon = Icons.Rounded.EmojiEvents, onClick = onOpenStats)
                    RowDivider()
                    ListRow(stringResource(R.string.parking_title), value = stringResource(R.string.parking_row_hint), icon = Icons.Rounded.LocalParking, onClick = onOpenParking)
                    RowDivider()
                    ListRow(stringResource(R.string.backup_title), value = stringResource(R.string.backup_subtitle), icon = Icons.Rounded.CloudUpload, onClick = onOpenBackup)
                }
            }
            item(key = "prefs") {
                SectionHeader(stringResource(R.string.me_section_preferences))
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.setting_language),
                        value = language.label(),
                        icon = Icons.Rounded.Language,
                        onClick = { sheet = "language" },
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.setting_theme),
                        value = settings.themeMode.label(),
                        icon = Icons.Rounded.DarkMode,
                        onClick = { sheet = "theme" },
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.setting_nepali_digits),
                        value = stringResource(R.string.setting_nepali_digits_hint),
                        icon = Icons.Rounded.Numbers,
                        onClick = {
                            val on = !settings.nepaliDigits
                            haptics.toggle(on)
                            viewModel.setNepaliDigits(on)
                        },
                        trailing = { Switch(checked = settings.nepaliDigits, onCheckedChange = null) },
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.setting_quick_fuel),
                        value = stringResource(R.string.setting_quick_fuel_hint),
                        icon = Icons.Rounded.LocalGasStation,
                        onClick = {
                            val on = !settings.quickFuelNotification
                            haptics.toggle(on)
                            viewModel.setQuickFuel(on)
                        },
                        trailing = { Switch(checked = settings.quickFuelNotification, onCheckedChange = null) },
                    )
                }
            }
            item(key = "device") {
                SectionHeader(stringResource(R.string.me_section_device))
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.battery_title),
                        value = stringResource(if (unrestricted) R.string.battery_status_ok else R.string.battery_status_restricted),
                        valueColor = if (unrestricted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.BatteryChargingFull,
                        onClick = onOpenBatteryGuide,
                    )
                    RowDivider()
                    ListRow(stringResource(R.string.mappack_title), value = stringResource(R.string.mappack_subtitle), icon = Icons.Rounded.Map, onClick = onOpenMapPack)
                    RowDivider()
                    ListRow(stringResource(R.string.reports_title), value = stringResource(R.string.reports_subtitle), icon = Icons.Rounded.ReportProblem, onClick = onOpenMapReports)
                }
            }
            item(key = "about") {
                SectionHeader(stringResource(R.string.me_section_about))
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.about_version),
                        value = BuildConfig.VERSION_NAME,
                        icon = Icons.Rounded.Info,
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.about_source),
                        value = REPO_URL.removePrefix("https://"),
                        icon = Icons.Rounded.Code,
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, REPO_URL.toUri())) }
                        },
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.about_licence),
                        value = stringResource(R.string.about_licence_value),
                        icon = Icons.Rounded.Gavel,
                    )
                }
            }
        }
    }

    when (sheet) {
        "language" -> ChoiceSheet(
            title = stringResource(R.string.setting_language),
            options = LanguageOption.entries,
            selected = language,
            label = { it.label() },
            onDismiss = { sheet = null },
            onSelect = { sheet = null; AppLanguages.set(it) },
        )
        "theme" -> ChoiceSheet(
            title = stringResource(R.string.setting_theme),
            options = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM),
            selected = settings.themeMode,
            label = { it.label() },
            onDismiss = { sheet = null },
            onSelect = { sheet = null; viewModel.setTheme(it) },
        )
    }
}

@Composable
private fun LanguageOption.label(): String = when (this) {
    LanguageOption.SYSTEM -> stringResource(R.string.language_system)
    // Language names are always written in their own language.
    LanguageOption.ENGLISH -> "English"
    LanguageOption.NEPALI -> "नेपाली"
}

@Composable
private fun ThemeMode.label(): String = stringResource(
    when (this) {
        ThemeMode.DARK -> R.string.theme_dark
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.SYSTEM -> R.string.theme_system
    },
)

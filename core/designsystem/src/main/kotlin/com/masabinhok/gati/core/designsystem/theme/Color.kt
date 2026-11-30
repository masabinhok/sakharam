package com.masabinhok.gati.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Gati palette: clean, light-first, with a deep teal accent.
// A fixed palette (no Material You dynamic colour), so the app looks the same
// on every phone.
// ─────────────────────────────────────────────────────────────────────────────

/** The brand accent. Also used outside Compose (widgets, notifications, map). */
val GatiTeal = Color(0xFF0F8B8D)
val GatiTealLight = Color(0xFF3CC3C4)

internal val GatiLightColors = lightColorScheme(
    primary = GatiTeal,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDF3F2),
    onPrimaryContainer = Color(0xFF053B3C),
    secondary = Color(0xFF1E9E61), // "good" green
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDF5E8),
    onSecondaryContainer = Color(0xFF0A3D24),
    tertiary = Color(0xFFE29A1E), // "attention" amber
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFF0D6),
    onTertiaryContainer = Color(0xFF4A3000),
    error = Color(0xFFD93F3F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE4E4),
    onErrorContainer = Color(0xFF5C1111),
    background = Color(0xFFF4F6F7),
    onBackground = Color(0xFF12181C),
    surface = Color(0xFFF4F6F7),
    onSurface = Color(0xFF12181C),
    surfaceVariant = Color(0xFFEDF0F2),
    onSurfaceVariant = Color(0xFF5F6B73),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFBFC),
    surfaceContainer = Color(0xFFFFFFFF), // cards
    surfaceContainerHigh = Color(0xFFF0F3F4),
    surfaceContainerHighest = Color(0xFFE7EBED),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE4E8EA),
    outline = Color(0xFFC4CCD1),
    outlineVariant = Color(0xFFE6EAEC),
    inverseSurface = Color(0xFF12181C),
    inverseOnSurface = Color(0xFFF4F6F7),
    inversePrimary = GatiTealLight,
    scrim = Color(0xFF000000),
)

internal val GatiDarkColors = darkColorScheme(
    primary = GatiTealLight,
    onPrimary = Color(0xFF00292A),
    primaryContainer = Color(0xFF0B3F40),
    onPrimaryContainer = Color(0xFFB8ECEB),
    secondary = Color(0xFF5FD39A),
    onSecondary = Color(0xFF00321A),
    secondaryContainer = Color(0xFF103A26),
    onSecondaryContainer = Color(0xFFC6F2DA),
    tertiary = Color(0xFFF2B54A),
    onTertiary = Color(0xFF3A2600),
    tertiaryContainer = Color(0xFF3D2C0A),
    onTertiaryContainer = Color(0xFFFFE3B0),
    error = Color(0xFFF26B6B),
    onError = Color(0xFF3B0606),
    errorContainer = Color(0xFF4A1515),
    onErrorContainer = Color(0xFFFFD9D9),
    background = Color(0xFF0D1214),
    onBackground = Color(0xFFE8EEF0),
    surface = Color(0xFF0D1214),
    onSurface = Color(0xFFE8EEF0),
    surfaceVariant = Color(0xFF1E272B),
    onSurfaceVariant = Color(0xFF9DAAB1),
    surfaceContainerLowest = Color(0xFF080C0D),
    surfaceContainerLow = Color(0xFF12191C),
    surfaceContainer = Color(0xFF161D20),
    surfaceContainerHigh = Color(0xFF1D2529),
    surfaceContainerHighest = Color(0xFF253034),
    surfaceBright = Color(0xFF2A3439),
    surfaceDim = Color(0xFF0D1214),
    outline = Color(0xFF3A464C),
    outlineVariant = Color(0xFF232C30),
    inverseSurface = Color(0xFFE8EEF0),
    inverseOnSurface = Color(0xFF0D1214),
    inversePrimary = GatiTeal,
    scrim = Color(0xFF000000),
)

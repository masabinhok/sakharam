package com.masabinhok.gati.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.masabinhok.gati.core.model.ThemeMode

/**
 * Wrap every screen in this. It applies the Gati colours,
 * the text styles and the rounded shapes.
 */
@Composable
fun GatiTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (isDarkTheme(themeMode)) GatiDarkColors else GatiLightColors,
        typography = GatiTypography,
        shapes = GatiShapes,
        content = content,
    )
}

@Composable
fun isDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

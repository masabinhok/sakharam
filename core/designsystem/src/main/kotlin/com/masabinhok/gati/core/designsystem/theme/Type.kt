package com.masabinhok.gati.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.masabinhok.gati.core.designsystem.R

/**
 * Poppins: a clean geometric sans with full Devanagari support, so English
 * and Nepali text share one look. Bundled in the app (works offline), OFL licence.
 */
val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight, letter: Double = 0.0) = TextStyle(
    fontFamily = Poppins,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = letter.sp,
)

/**
 * The type scale. Poppins runs wide, so sizes are a little smaller than
 * Material's defaults; headings are bold for a confident, Pathao-like feel.
 */
internal val GatiTypography = Typography(
    displayLarge = style(48, 56, FontWeight.Bold),
    displayMedium = style(38, 46, FontWeight.Bold),
    displaySmall = style(30, 38, FontWeight.Bold),
    headlineLarge = style(26, 34, FontWeight.Bold),
    headlineMedium = style(23, 30, FontWeight.Bold),
    headlineSmall = style(20, 28, FontWeight.SemiBold),
    titleLarge = style(19, 26, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(15, 23, FontWeight.Normal),
    bodyMedium = style(14, 21, FontWeight.Normal),
    bodySmall = style(12, 18, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.SemiBold),
    labelMedium = style(12, 16, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Medium),
)

/** Big numbers on stat cards ("48.2 km/l"). */
val StatNumberStyle = style(28, 34, FontWeight.Bold)

package com.tertiaryinfotech.aiexams.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Light palette matching the iOS app and the Tertiary Exams website
 * (exams.tertiaryinfotech.com). Like iOS, the app is locked to light.
 */
val BrandPrimary = Color(0xFF1D5BF0)
val BrandSecondary = Color(0xFF0E8A62)
val BrandHighlight = Color(0xFFE58A00)
val Navy = Color(0xFF0A3479)
val Ink = Color(0xFF0E1A33)
val MutedInk = Color(0xFF52617D)
val Line = Color(0xFFD6E0F0)
val Accent = Color(0xFFCDDCF6)
val AppBackground = Color(0xFFF4F8FF)

/** Blue headline gradient used on the website hero. */
val HeadlineGradient = Brush.horizontalGradient(listOf(Color(0xFF1D5BF0), Color(0xFF3B82F6), Color(0xFF0A3479)))

private val LightColors = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1EAFD),
    onPrimaryContainer = Navy,
    secondary = BrandSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF1EA),
    onSecondaryContainer = Color(0xFF07583E),
    tertiary = BrandHighlight,
    background = AppBackground,
    onBackground = Ink,
    surface = AppBackground,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE6EDF8),
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE6EDF8),
    outline = Color(0xFFB6C3DA),
    outlineVariant = Line,
    error = Color(0xFFDC2626),
)

/** Pass / correct, fail / wrong and flag colours (iOS Theme.pass / fail / highlight). */
object ExamColors {
    val pass = Color(0xFF15803D)
    val passContainer = Color(0x2415803D)
    val fail = Color(0xFFDC2626)
    val failContainer = Color(0x24DC2626)
    val flag = BrandHighlight
}

@Composable
fun AIExamsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}

package com.tertiaryinfotech.aiexams.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Brand palette shared with the iOS app and the website (navy + brand blue).
val BrandPrimary = Color(0xFF0D5CEB)
val BrandSecondary = Color(0xFF008C94)
val BrandHighlight = Color(0xFFEDA321)
val Navy = Color(0xFF0B1F44)

private val LightColors = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FF),
    onPrimaryContainer = Color(0xFF0A2A6B),
    secondary = BrandSecondary,
    secondaryContainer = Color(0xFFDCE6FF),
    onSecondaryContainer = Color(0xFF0A2A6B),
    tertiary = BrandHighlight,
    background = Color(0xFFF1F5FC),
    onBackground = Navy,
    surface = Color(0xFFF1F5FC),
    onSurface = Navy,
    surfaceVariant = Color(0xFFE3EAF6),
    onSurfaceVariant = Color(0xFF46546E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEAF0FA),
    surfaceContainerHigh = Color(0xFFE3EAF6),
    outline = Color(0xFFB6C3DA),
    outlineVariant = Color(0xFFD5DEEC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7AA5FF),
    onPrimary = Color(0xFF002A76),
    primaryContainer = Color(0xFF1A3F8F),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFF4DBFC6),
    secondaryContainer = Color(0xFF1A3F8F),
    onSecondaryContainer = Color(0xFFDCE6FF),
    tertiary = BrandHighlight,
    background = Color(0xFF0A1428),
    onBackground = Color(0xFFE3E9F5),
    surface = Color(0xFF0A1428),
    onSurface = Color(0xFFE3E9F5),
    surfaceVariant = Color(0xFF1B2A47),
    onSurfaceVariant = Color(0xFFB2BFD8),
    surfaceContainerLowest = Color(0xFF07101F),
    surfaceContainerLow = Color(0xFF13203A),
    surfaceContainer = Color(0xFF162441),
    surfaceContainerHigh = Color(0xFF1B2A47),
    outline = Color(0xFF3C4E70),
    outlineVariant = Color(0xFF263755),
)

/** Pass / correct and fail / wrong colours, readable in both themes. */
object ExamColors {
    val pass: Color @Composable @ReadOnlyComposable get() =
        if (isSystemInDarkTheme()) Color(0xFF5BD69A) else Color(0xFF0F7A47)
    val passContainer: Color @Composable @ReadOnlyComposable get() =
        if (isSystemInDarkTheme()) Color(0xFF0E3A27) else Color(0xFFDDF5E8)
    val fail: Color @Composable @ReadOnlyComposable get() =
        if (isSystemInDarkTheme()) Color(0xFFFF8A80) else Color(0xFFB3261E)
    val failContainer: Color @Composable @ReadOnlyComposable get() =
        if (isSystemInDarkTheme()) Color(0xFF4A1715) else Color(0xFFFDE3E1)
    val flag: Color @Composable @ReadOnlyComposable get() =
        if (isSystemInDarkTheme()) Color(0xFFFFC966) else Color(0xFFA25F00)
}

@Composable
fun AIExamsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}

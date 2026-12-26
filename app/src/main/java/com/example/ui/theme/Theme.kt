package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DmqsExtendedColors(
    val positive: Color,
    val positiveContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val purpleTint: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val isDark: Boolean
)

val LightDmqsExtended = DmqsExtendedColors(
    positive = DmqsGreen,
    positiveContainer = DmqsLightGreen,
    negative = DmqsRed,
    negativeContainer = DmqsLightRed,
    info = DmqsBlue,
    infoContainer = DmqsLightBlue,
    warning = DmqsYellow,
    warningContainer = DmqsLightYellow,
    purpleTint = DmqsLightPurple,
    cardBorder = DmqsBorder,
    subtleSurface = Color(0xFFF3F1F9),
    isDark = false
)

val DarkDmqsExtended = DmqsExtendedColors(
    positive = Color(0xFF47CE91),
    positiveContainer = DmqsDarkGreenTint,
    negative = Color(0xFFF06A6A),
    negativeContainer = DmqsDarkRedTint,
    info = Color(0xFF5CA1F6),
    infoContainer = DmqsDarkBlueTint,
    warning = DmqsYellow,
    warningContainer = DmqsDarkYellowTint,
    purpleTint = DmqsDarkPurpleTint,
    cardBorder = DmqsDarkBorder,
    subtleSurface = DmqsDarkSurfaceHigh,
    isDark = true
)

val LocalDmqsColors = staticCompositionLocalOf { LightDmqsExtended }

private val LightColorScheme = lightColorScheme(
    primary = DmqsPurple,
    onPrimary = DmqsWhite,
    primaryContainer = DmqsLightPurple,
    onPrimaryContainer = DmqsDeepPurple,
    secondary = DmqsBlue,
    onSecondary = DmqsWhite,
    secondaryContainer = DmqsLightBlue,
    onSecondaryContainer = DmqsBlue,
    tertiary = DmqsGreen,
    onTertiary = DmqsWhite,
    tertiaryContainer = DmqsLightGreen,
    onTertiaryContainer = DmqsGreen,
    error = DmqsRed,
    onError = DmqsWhite,
    errorContainer = DmqsLightRed,
    onErrorContainer = DmqsRed,
    background = DmqsBackground,
    onBackground = DmqsDarkText,
    surface = DmqsWhite,
    onSurface = DmqsDarkText,
    surfaceVariant = DmqsLightPurple,
    onSurfaceVariant = DmqsSecondaryText,
    outline = DmqsBorder,
    outlineVariant = Color(0xFFE2DFEC)
)

private val DarkColorScheme = darkColorScheme(
    primary = DmqsPurple,
    onPrimary = DmqsWhite,
    primaryContainer = DmqsDarkPurpleTint,
    onPrimaryContainer = Color(0xFFD6C3FF),
    secondary = Color(0xFF5CA1F6),
    onSecondary = DmqsDarkBackground,
    secondaryContainer = DmqsDarkBlueTint,
    onSecondaryContainer = Color(0xFFC2DEFF),
    tertiary = Color(0xFF47CE91),
    onTertiary = DmqsDarkBackground,
    tertiaryContainer = DmqsDarkGreenTint,
    onTertiaryContainer = Color(0xFFB5F2D6),
    error = Color(0xFFF06A6A),
    onError = DmqsDarkBackground,
    errorContainer = DmqsDarkRedTint,
    onErrorContainer = Color(0xFFFFCCCC),
    background = DmqsDarkBackground,
    onBackground = DmqsDarkTextPrimary,
    surface = DmqsDarkSurface,
    onSurface = DmqsDarkTextPrimary,
    surfaceVariant = DmqsDarkSurfaceHigh,
    onSurfaceVariant = DmqsDarkTextSecondary,
    outline = DmqsDarkBorder,
    outlineVariant = Color(0xFF3A3552)
)

private val DmqsShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun DMQSResearchTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val scheme = if (useDark) DarkColorScheme else LightColorScheme
    val extended = if (useDark) DarkDmqsExtended else LightDmqsExtended

    CompositionLocalProvider(LocalDmqsColors provides extended) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            shapes = DmqsShapes,
            content = content
        )
    }
}

object DmqsTheme {
    val colors: DmqsExtendedColors
        @Composable get() = LocalDmqsColors.current
}

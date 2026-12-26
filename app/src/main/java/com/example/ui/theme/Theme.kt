package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = PureWhite,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldAccent,
    onSecondary = InkPrimary,
    secondaryContainer = GoldLight,
    onSecondaryContainer = GoldDark,
    tertiary = EmeraldMedium,
    onTertiary = PureWhite,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = BorderWarm,
    error = DangerRed,
    onError = PureWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = EmeraldDeep,
    primaryContainer = EmeraldMedium,
    onPrimaryContainer = PureWhite,
    secondary = GoldLight,
    onSecondary = InkPrimary,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = GoldLight,
    tertiary = EmeraldSoft,
    onTertiary = EmeraldDeep,
    background = DarkSurface,
    onBackground = DarkCreamText,
    surface = DarkSurfaceElevated,
    onSurface = DarkCreamText,
    surfaceVariant = EmeraldDeep,
    onSurfaceVariant = GoldLight,
    outline = EmeraldMedium,
    error = DangerRed,
    onError = PureWhite
)

val DarulHikamShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun DarulHikamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DarulHikamTypography,
        shapes = DarulHikamShapes,
        content = content
    )
}

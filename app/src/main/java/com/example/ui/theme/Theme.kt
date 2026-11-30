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
    primary = BrandGreen,
    onPrimary = BrandWhite,
    primaryContainer = BrandLightGreen,
    onPrimaryContainer = BrandDarkGreen,
    secondary = AccentLightOrange,
    onSecondary = AccentOnLightOrange,
    secondaryContainer = AccentLightOrange,
    onSecondaryContainer = AccentOnLightOrange,
    tertiary = AccentLightSkyBlue,
    onTertiary = AccentOnLightSkyBlue,
    tertiaryContainer = AccentLightSkyBlue,
    onTertiaryContainer = AccentOnLightSkyBlue,
    background = BrandMintSurface,
    onBackground = TextPrimary,
    surface = BrandWhite,
    onSurface = TextPrimary,
    surfaceVariant = BrandLightGreen,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    outlineVariant = DividerSubtle,
    error = StatusUnpaidText,
    onError = BrandWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = BrandDarkGreen,
    onPrimaryContainer = BrandLightGreen,
    secondary = AccentLightOrange,
    onSecondary = AccentOnLightOrange,
    secondaryContainer = AccentOnLightOrange,
    onSecondaryContainer = AccentLightOrange,
    tertiary = AccentLightSkyBlue,
    onTertiary = AccentOnLightSkyBlue,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = ColorTokens.DarkOutline,
    outlineVariant = DarkSurfaceVariant
)

private object ColorTokens {
    val DarkOutline = androidx.compose.ui.graphics.Color(0xFF2B4A38)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun SattiTararTimirTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}

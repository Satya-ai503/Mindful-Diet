package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = MindfulGreenPrimary,
    onPrimary = MindfulGreenOnPrimary,
    primaryContainer = MindfulGreenContainer,
    onPrimaryContainer = MindfulGreenOnContainer,
    secondary = MindfulTerracotta,
    onSecondary = MindfulGreenOnPrimary,
    secondaryContainer = MindfulTerracottaContainer,
    onSecondaryContainer = MindfulTerracottaOnContainer,
    tertiary = MindfulTurmeric,
    tertiaryContainer = MindfulTurmericContainer,
    onTertiaryContainer = MindfulTurmericOnContainer,
    background = Color.Transparent,
    onBackground = MindfulTextPrimary,
    surface = MindfulSurfaceWhite.copy(alpha = 0.94f),
    onSurface = MindfulTextPrimary,
    surfaceVariant = MindfulSurfaceVariant.copy(alpha = 0.90f),
    onSurfaceVariant = MindfulTextSecondary,
    outline = MindfulOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = MindfulDarkPrimary,
    onPrimary = MindfulDarkOnPrimary,
    primaryContainer = MindfulDarkPrimaryContainer,
    onPrimaryContainer = MindfulDarkOnPrimaryContainer,
    secondary = MindfulTurmeric,
    onSecondary = MindfulDarkOnPrimary,
    secondaryContainer = MindfulDarkSurfaceVariant,
    onSecondaryContainer = MindfulDarkTextPrimary,
    tertiary = MindfulTerracotta,
    background = Color.Transparent,
    onBackground = MindfulDarkTextPrimary,
    surface = MindfulDarkSurface.copy(alpha = 0.90f),
    onSurface = MindfulDarkTextPrimary,
    surfaceVariant = MindfulDarkSurfaceVariant.copy(alpha = 0.88f),
    onSurfaceVariant = MindfulDarkTextSecondary,
    outline = MindfulDarkTextSecondary
)

private val HighContrastColorScheme = lightColorScheme(
    primary = HCPrimary,
    onPrimary = HCOnPrimary,
    primaryContainer = HCPrimary,
    onPrimaryContainer = HCOnPrimary,
    secondary = HCPrimary,
    onSecondary = HCOnPrimary,
    background = HCBackground,
    onBackground = HCText,
    surface = HCSurface,
    onSurface = HCText,
    surfaceVariant = HCBackground,
    onSurfaceVariant = HCText,
    outline = HCOutline
)

@Composable
fun MindfulDietTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        highContrast -> HighContrastColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val HighDensityColorScheme = lightColorScheme(
    primary = HighDensityPrimary,
    primaryContainer = HighDensityContainer,
    secondary = HighDensityGreen,
    secondaryContainer = HighDensityPinkAccent,
    tertiary = HighDensityAmber,
    background = HighDensityBackground,
    surface = HighDensityWhite,
    surfaceVariant = HighDensityContainer,
    onPrimary = HighDensityWhite,
    onSecondary = HighDensityWhite,
    onTertiary = HighDensityWhite,
    onBackground = HighDensityTextPrimary,
    onSurface = HighDensityTextPrimary,
    onSurfaceVariant = HighDensityTextSecondary
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Use the warm High Density light-based design theme
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HighDensityColorScheme,
        typography = Typography,
        content = content
    )
}

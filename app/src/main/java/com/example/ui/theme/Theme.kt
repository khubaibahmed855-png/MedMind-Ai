package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = MedicalBluePrimaryDark,
    secondary = MedicalBlueSecondaryDark,
    tertiary = MedicalBlueTertiaryDark,
    background = MedicalBackgroundDark,
    surface = MedicalSurfaceDark,
    onPrimary = MedicalBackgroundDark,
    onSecondary = MedicalBackgroundDark,
    onTertiary = MedicalBackgroundDark,
    onBackground = MedicalTextLight,
    onSurface = MedicalTextLight,
    surfaceVariant = MedicalSurfaceDark
)

private val LightColorScheme = lightColorScheme(
    primary = MedicalBluePrimary,
    secondary = MedicalBlueSecondary,
    tertiary = MedicalBlueTertiary,
    background = MedicalBackgroundLight,
    surface = MedicalSurfaceLight,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    onSecondary = MedicalAccentAlert, // Deep Navy
    onTertiary = androidx.compose.ui.graphics.Color.White,
    onBackground = MedicalTextDark,
    onSurface = MedicalTextDark,
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFDEE3E5) // Muted slate gray border tone
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Let's use our clean medical blue theme directly
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

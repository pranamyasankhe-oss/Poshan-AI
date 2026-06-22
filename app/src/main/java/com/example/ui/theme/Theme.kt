package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = SophisticatedEmeraldPrimary,
    onPrimary = SophisticatedDarkBg,
    primaryContainer = SophisticatedZincSurface,
    onPrimaryContainer = SlateIceGray,
    secondary = SophisticatedEmeraldPrimaryVariant,
    onSecondary = SlateLightWhite,
    tertiary = SophisticatedAmberCarbs,
    onTertiary = SophisticatedDarkBg,
    background = SophisticatedDarkBg,
    onBackground = SlateLightWhite,
    surface = SophisticatedZincSurface,
    onSurface = SlateIceGray,
    surfaceVariant = SophisticatedSurfaceVariant,
    onSurfaceVariant = SlateMutedGray,
    error = CrimsonAlert,
    onError = SlateLightWhite
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = SlateLightWhite,
    primaryContainer = Color(0xFFA7F3D0),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = LightSecondary,
    onSecondary = SlateLightWhite,
    tertiary = LightTertiary,
    onTertiary = SlateLightWhite,
    background = LightBackground,
    onBackground = Color(0xFF1E293B),
    surface = LightSurface,
    onSurface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    error = Color(0xFFEF4444),
    onError = SlateLightWhite
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

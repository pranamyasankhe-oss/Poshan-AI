package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color

// Sophisticated Dark Design Colors
val SophisticatedDarkBg = Color(0xFF0A0A0A)
val SophisticatedZincSurface = Color(0xFF141416)
val SophisticatedSurfaceVariant = Color(0xFF1E1E20)
val SophisticatedEmeraldPrimary = Color(0xFF10b981)
val SophisticatedEmeraldPrimaryVariant = Color(0xFF047857)
val SophisticatedAmberCarbs = Color(0xFFfbbf24)
val SophisticatedRoseFat = Color(0xFFfb7185)

val SlateLightWhite = Color(0xFFF1F5F9)
val SlateIceGray = Color(0xFFE2E8F0)
val SlateMutedGray = Color(0xFF94A3B8)
val SlateDeepMuted = Color(0xFF64748B)

val CrimsonAlert = Color(0xFFEF4444)

// Dark M3 mappings
val DarkPrimary = SophisticatedEmeraldPrimary
val DarkSecondary = SophisticatedEmeraldPrimaryVariant
val DarkTertiary = SophisticatedAmberCarbs
val DarkBackground = SophisticatedDarkBg
val DarkSurface = SophisticatedZincSurface

// Light fallback mappings (kept consistent with a clean premium dark-focused contrast)
val LightPrimary = Color(0xFF0D9488) // Clean Teal
val LightSecondary = Color(0xFF0F766E)
val LightTertiary = Color(0xFFD97706)
val LightBackground = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)

// Helper for quick adaptive design
@Composable
fun adaptiveColor(dark: Color, light: Color): Color {
    return if (MaterialTheme.colorScheme.background == LightBackground) light else dark
}

// Sophisticated Dark Design / Backward-compatibility color aliases for MainAppScreen
val ForestDeepBg: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == LightBackground) LightBackground else SophisticatedDarkBg

val ForestDeepSurface: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == LightBackground) LightSurface else SophisticatedZincSurface

val ForestTealPrimary: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == LightBackground) LightPrimary else SophisticatedEmeraldPrimary

val ForestTealVariant: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == LightBackground) LightSecondary else SophisticatedEmeraldPrimaryVariant

val HealthLimeAccent: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == LightBackground) Color(0xFF0D9488) else Color(0xFF34D399)

val MintWhite: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == LightBackground) Color(0xFF0F172A) else SlateLightWhite

val MintIce: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == LightBackground) Color(0xFF334155) else SlateIceGray

val SoftTealGray: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == LightBackground) Color(0xFF64748B) else SlateMutedGray




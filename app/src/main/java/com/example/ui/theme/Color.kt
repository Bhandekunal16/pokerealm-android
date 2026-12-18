package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// Core PokéRealm Palette
val MidnightBg = Color(0xFF0E1424)
val DeepSlateSurface = Color(0xFF161F35)
val ElevatedCardSurface = Color(0xFF1F2A44)
val CrimsonOrb = Color(0xFFE63946)
val CrimsonOrbDark = Color(0xFFB32430)
val GoldenCompass = Color(0xFFFFB703)
val EmeraldMeadow = Color(0xFF2EC4B6)
val SapphireSky = Color(0xFF3A86FF)
val SoftCreamText = Color(0xFFF8FAFC)
val MutedSlateText = Color(0xFF94A3B8)
val OutlineSubtle = Color(0xFF2D3B5E)

// Light Theme Palette
val LightCanvas = Color(0xFFF4F7FB)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE8EEF7)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// Status & HP Bar Colors
val HpGreen = Color(0xFF22C55E)
val HpAmber = Color(0xFFF59E0B)
val HpRed = Color(0xFFEF4444)
val ExpCyan = Color(0xFF38BDF8)
val PoisonPurple = Color(0xFFA855F7)
val PoisonBadgePurple = Color(0xFF9333EA)
val SleepStatusGray = Color(0xFF64748B)
val FaintedDotGray = Color(0xFF475569)

// Overworld & Battle Atmospheric Tokens
val DeepNavyBg = Color(0xFF070C18)
val VignetteNavy = Color(0xFF060B17)
val OverworldGlassSurface = Color(0xFF0E162B)
val OverworldControlSurface = Color(0xFF0F172A)
val PvpArenaBgTop = Color(0xFF0E1B31)
val PvpArenaBgMid = Color(0xFF172D4B)
val PvpArenaBgBottom = Color(0xFF111827)
val PvpStageSkyTop = Color(0xFF1F3C66)
val PvpStageSkyHorizon = Color(0xFF2B5B78)
val PvpStageTurfTop = Color(0xFF2D5A3D)
val PvpStageTurfBottom = Color(0xFF1F402B)
val PvpPlateBg = Color(0xEE111827)
val SoftLightText = Color(0xFFF1F5F9)
val SlateLabelText = Color(0xFFCBD5E1)

fun pokemonTypeColor(type: String): Color =
  when (type.lowercase()) {
    "fire" -> Color(0xFFF97316)
    "water" -> Color(0xFF3B82F6)
    "grass" -> Color(0xFF22C55E)
    "electric" -> Color(0xFFEAB308)
    "psychic" -> Color(0xFFEC4899)
    "ghost" -> Color(0xFF8B5CF6)
    "rock" -> Color(0xFFA16207)
    "ground" -> Color(0xFFD97706)
    "ice" -> Color(0xFF06B6D4)
    "dragon" -> Color(0xFF6366F1)
    "flying" -> Color(0xFF60A5FA)
    "bug" -> Color(0xFF84CC16)
    "poison" -> Color(0xFFA855F7)
    "fighting" -> Color(0xFFDC2626)
    "dark" -> Color(0xFF475569)
    "steel" -> Color(0xFF64748B)
    "fairy" -> Color(0xFFF472B6)
    else -> Color(0xFF94A3B8)
  }

fun adaptiveAccentOn(
  surface: Color,
  accent: Color,
  darkMixRatio: Float = 0.48f,
): Color = if (surface.luminance() < 0.5f) accent else lerp(accent, MidnightBg, darkMixRatio)

@Composable
fun adaptiveAccent(
  accent: Color,
  darkMixRatio: Float = 0.48f,
): Color = adaptiveAccentOn(MaterialTheme.colorScheme.surface, accent, darkMixRatio)

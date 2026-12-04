package com.example.ui.theme

import androidx.compose.ui.graphics.Color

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

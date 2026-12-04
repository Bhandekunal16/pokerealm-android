package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PokeRealmDarkColorScheme =
  darkColorScheme(
    primary = CrimsonOrb,
    onPrimary = SoftCreamText,
    primaryContainer = CrimsonOrbDark,
    onPrimaryContainer = SoftCreamText,
    secondary = GoldenCompass,
    onSecondary = MidnightBg,
    secondaryContainer = ElevatedCardSurface,
    onSecondaryContainer = GoldenCompass,
    tertiary = EmeraldMeadow,
    onTertiary = MidnightBg,
    background = MidnightBg,
    onBackground = SoftCreamText,
    surface = DeepSlateSurface,
    onSurface = SoftCreamText,
    surfaceVariant = ElevatedCardSurface,
    onSurfaceVariant = MutedSlateText,
    outline = OutlineSubtle,
  )

private val PokeRealmLightColorScheme =
  lightColorScheme(
    primary = CrimsonOrb,
    onPrimary = LightSurface,
    primaryContainer = CrimsonOrb.copy(alpha = 0.14f),
    onPrimaryContainer = CrimsonOrbDark,
    secondary = SapphireSky,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    tertiary = EmeraldMeadow,
    onTertiary = LightSurface,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightTextSecondary.copy(alpha = 0.25f),
  )

val PokeRealmShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun PokeRealmTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) PokeRealmDarkColorScheme else PokeRealmLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = PokeRealmShapes,
    content = content,
  )
}

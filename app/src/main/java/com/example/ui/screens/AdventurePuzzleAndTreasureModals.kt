package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.ChestRarity
import com.example.domain.model.ItemCategory
import com.example.domain.model.PuzzleType
import com.example.ui.components.PokeRealmPopupDialog
import com.example.ui.components.chestPaletteForRarity
import com.example.ui.components.drawChestGroundBase
import com.example.ui.components.drawTreasureChest
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.viewmodel.AdventureDialog

@Composable
internal fun AdventurePuzzleChallengeDialog(
  dialog: AdventureDialog.PuzzleChallenge,
  trainerBadges: Int,
  onDismiss: () -> Unit,
  onSolvePuzzle: (AdventurePuzzle, Int) -> Unit,
) {
  val puzzle = dialog.puzzle
  if (puzzle.puzzleType == PuzzleType.SWITCH_SEQUENCE) {
    val glyphs = listOf("Dawn", "Solar", "Flame")
    val selected = remember(puzzle.id) { mutableStateListOf<String>() }
    val aligned = selected.toList() == glyphs

    PokeRealmPopupDialog(
      title = puzzle.title,
      subtitle = "Ancient Rune Alignment",
      badgeText = "Obelisk Puzzle",
      icon = Icons.Filled.AutoAwesome,
      accentColor = GoldenCompass,
      secondaryAccent = CrimsonOrb,
      testTagPrefix = "rune_puzzle",
      onDismiss = onDismiss,
      primaryButtonLabel = "Unseal Sanctuary",
      primaryButtonEnabled = aligned || dialog.isSolved,
      primaryButtonColor = GoldenCompass,
      primaryButtonTestTag = "confirm_solve_puzzle_button",
      onPrimaryClick = { onSolvePuzzle(puzzle, trainerBadges) },
      secondaryButtonLabel = if (selected.isNotEmpty() && !aligned) "Reset Runes" else "Close",
      onSecondaryClick = {
        if (selected.isNotEmpty() && !aligned) selected.clear() else onDismiss()
      },
    ) {
      Text(
        text = puzzle.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = GoldenCompass.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.40f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Tap the three obelisk runes in order: Dawn -> Solar -> Flame.",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = adaptiveAccent(GoldenCompass),
          modifier = Modifier.padding(10.dp),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        glyphs.forEach { glyph ->
          val active = glyph in selected
          Surface(
            shape = RoundedCornerShape(12.dp),
            color =
              if (active) GoldenCompass.copy(alpha = 0.26f)
              else MaterialTheme.colorScheme.surfaceVariant,
            border =
              BorderStroke(
                1.5.dp,
                if (active) GoldenCompass else MaterialTheme.colorScheme.outline,
              ),
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !active && !dialog.isSolved) {
                  selected.add(glyph)
                }
                .testTag("rune_glyph_$glyph"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = glyph,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (active) adaptiveAccent(GoldenCompass) else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
      if (selected.isNotEmpty() && !aligned && selected.size == glyphs.size) {
        Text(
          text = "Wrong rune order! Tap Reset Runes and try Dawn -> Solar -> Flame.",
          style = MaterialTheme.typography.bodySmall,
          color = CrimsonOrb,
        )
      }
    }
  } else {
    val actionLabel =
      when (puzzle.puzzleType) {
        PuzzleType.KEY_DOOR -> if (dialog.hasRequiredKey) "Use Key & Unlock" else "Locked"
        PuzzleType.BOULDER_PLATE -> "Push Boulder"
        PuzzleType.SECRET_PASSAGE -> "Activate Switch"
        PuzzleType.SWITCH_SEQUENCE -> "Activate"
      }
    val missingKey = puzzle.puzzleType == PuzzleType.KEY_DOOR && !dialog.hasRequiredKey
    PokeRealmPopupDialog(
      title = puzzle.title,
      subtitle = if (missingKey) "Key Required" else "Interactive Mechanism",
      badgeText = "Environmental Puzzle",
      icon = if (puzzle.puzzleType == PuzzleType.KEY_DOOR) Icons.Filled.Key else Icons.Filled.LockOpen,
      accentColor = if (missingKey) CrimsonOrb else GoldenCompass,
      secondaryAccent = EmeraldMeadow,
      testTagPrefix = "puzzle_challenge",
      onDismiss = onDismiss,
      primaryButtonLabel = actionLabel,
      primaryButtonEnabled = dialog.hasRequiredKey && !dialog.isSolved,
      primaryButtonColor = EmeraldMeadow,
      primaryButtonTestTag = "confirm_solve_puzzle_button",
      onPrimaryClick = { onSolvePuzzle(puzzle, trainerBadges) },
      secondaryButtonLabel = "Cancel",
      onSecondaryClick = onDismiss,
    ) {
      Text(
        text = puzzle.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = (if (missingKey) CrimsonOrb else EmeraldMeadow).copy(alpha = 0.12f),
        border = BorderStroke(1.dp, (if (missingKey) CrimsonOrb else EmeraldMeadow).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = if (missingKey) "Key Missing: ${puzzle.hint}" else "Hint: ${puzzle.hint}",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          color = if (missingKey) CrimsonOrb else adaptiveAccent(EmeraldMeadow),
          modifier = Modifier.padding(12.dp),
        )
      }
    }
  }
}

@Composable
internal fun AdventureTreasureOpenedDialog(
  dialog: AdventureDialog.TreasureOpened,
  onDismiss: () -> Unit,
) {
  val rarity = dialog.treasure.rarity
  val rarityPalette = chestPaletteForRarity(rarity)
  val (primaryAccent, secondaryAccent) =
    when (rarity) {
      ChestRarity.COMMON -> GoldenCompass to EmeraldMeadow
      ChestRarity.RARE -> SapphireSky to GoldenCompass
      ChestRarity.EPIC -> Color(0xFFA855F7) to ExpCyan
      ChestRarity.LEGENDARY -> GoldenCompass to CrimsonOrb
    }
  val heroOpen = remember(dialog.treasure.id) { Animatable(0.25f) }
  LaunchedEffect(dialog.treasure.id) {
    heroOpen.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
  }
  val shimmer = rememberInfiniteTransition(label = "treasure_popup_shimmer")
  val pulseAlpha by shimmer.animateFloat(
    initialValue = 0.65f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
    label = "treasure_popup_pulse",
  )
  val particlePhase by shimmer.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
    label = "treasure_popup_particles",
  )

  PokeRealmPopupDialog(
    title = dialog.treasure.name,
    subtitle = "Added to Your Inventory",
    badgeText = rarity.label,
    icon = Icons.Filled.CardGiftcard,
    accentColor = primaryAccent,
    secondaryAccent = secondaryAccent,
    testTagPrefix = "treasure_opened",
    onDismiss = onDismiss,
    primaryButtonLabel = "Awesome!",
    primaryButtonColor = primaryAccent,
    onPrimaryClick = onDismiss,
  ) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = primaryAccent.copy(alpha = 0.12f),
      border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.45f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.radialGradient(
                colors = listOf(rarityPalette.auraGlow.copy(alpha = 0.22f), Color.Transparent)
              )
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Canvas(modifier = Modifier.size(108.dp)) {
          drawChestGroundBase(
            left = 0f,
            top = size.height * 0.12f,
            tileW = size.width,
            tileH = size.height * 0.88f,
            rarity = rarity,
            opened = false,
            isSealed = false,
            isHighlighted = true,
            pulseAlpha = pulseAlpha,
          )
          drawTreasureChest(
            left = 0f,
            top = size.height * 0.12f,
            tileW = size.width,
            tileH = size.height * 0.88f,
            rarity = rarity,
            openProgress = heroOpen.value,
            openedIdle = false,
            isSealed = false,
            isHighlighted = false,
            pulseAlpha = pulseAlpha,
            particlePhase = particlePhase,
          )
        }
        Text(
          text = dialog.treasure.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (dialog.itemName != null && dialog.itemQuantity > 0) {
        val (itemIcon, itemColor) =
          when (dialog.itemCategory) {
            ItemCategory.BALL -> Icons.Filled.CatchingPokemon to CrimsonOrb
            ItemCategory.POTION -> Icons.Filled.Healing to EmeraldMeadow
            ItemCategory.STONE, null -> Icons.Filled.AutoAwesome to GoldenCompass
          }
        TreasureRewardRow(
          icon = itemIcon,
          tint = itemColor,
          title = dialog.itemName,
          subtitle = "Bag Inventory Item",
          quantityLabel = "x${dialog.itemQuantity}",
        )
      }

      if (dialog.keyName != null) {
        TreasureRewardRow(
          icon = Icons.Filled.Key,
          tint = SapphireSky,
          title = dialog.keyName,
          subtitle = "Unlocks Sealed Doors",
          quantityLabel = "KEY",
        )
      }

      if (dialog.coinsGranted > 0) {
        TreasureRewardRow(
          icon = Icons.Filled.MonetizationOn,
          tint = GoldenCompass,
          title = "PokéCoins",
          subtitle = "Trainer Wallet",
          quantityLabel = "+${dialog.coinsGranted}",
        )
      }
    }
  }
}

@Composable
private fun TreasureRewardRow(
  icon: ImageVector,
  tint: Color,
  title: String,
  subtitle: String,
  quantityLabel: String,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.42f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      val inkTint = adaptiveAccent(tint)
      Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
        modifier = Modifier.size(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = inkTint,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
      ) {
        Text(
          text = quantityLabel,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.ExtraBold,
          color = inkTint,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }
  }
}

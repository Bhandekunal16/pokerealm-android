package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import kotlin.math.abs
import kotlin.math.hypot

/** Dark translucent navy palette matching the PokéRealm mobile RPG HUD aesthetic. */
object FloatingHudColors {
  val NavyGlass = Color(0xFF0E162B).copy(alpha = 0.72f)
  val NavyGlassPressed = Color(0xFF1A284A).copy(alpha = 0.88f)
  val NavyBorder = Color(0xFFE2E8F0).copy(alpha = 0.24f)
  val SecondaryBlueGlass = Color(0xFF1D3B78).copy(alpha = 0.80f)
  val SecondaryBlueBorder = Color(0xFF60A5FA).copy(alpha = 0.48f)
  val PrimaryRed = Color(0xFFE11D48)
  val PrimaryRedBright = Color(0xFFFB7185)
  val PrimaryRedDisabled = Color(0xFF1E293B).copy(alpha = 0.62f)
  val LabelShadowBg = Color(0xFF060B17).copy(alpha = 0.70f)
}

/**
 * Pure directional deadzone quantizer for the 4-way virtual joystick.
 * Returns `(dx, dy)` in `{-1, 0, 1}` with at most one non-zero axis, or `0 to 0` inside deadzone.
 */
fun quantizeJoystickDirection(
  deltaX: Float,
  deltaY: Float,
  deadzonePx: Float,
): Pair<Int, Int> {
  val dist = hypot(deltaX.toDouble(), deltaY.toDouble()).toFloat()
  if (dist < deadzonePx) return 0 to 0
  return if (abs(deltaX) >= abs(deltaY)) {
    (if (deltaX > 0f) 1 else -1) to 0
  } else {
    0 to (if (deltaY > 0f) 1 else -1)
  }
}

/** Resolved descriptor for the floating primary contextual action button. */
data class PrimaryHudActionSpec(
  val label: String,
  val contentDescription: String,
  val icon: ImageVector,
  val enabled: Boolean,
  val triggersSearchWild: Boolean = false,
)

/**
 * Resolves the single dynamic primary contextual action based on player proximity.
 * Never shows irrelevant interactions simultaneously.
 */
fun resolvePrimaryHudAction(
  nearbyInteraction: NearbyInteraction?,
  isStandingInGrass: Boolean,
  isBusy: Boolean = false,
): PrimaryHudActionSpec {
  if (isBusy) {
    return PrimaryHudActionSpec(
      label = "Opening...",
      contentDescription = "Opening treasure chest",
      icon = Icons.Filled.Inventory2,
      enabled = false,
    )
  }
  if (nearbyInteraction != null) {
    val available = nearbyInteraction.isAvailable
    return when (nearbyInteraction.kind) {
      InteractionKind.SHRINE ->
        PrimaryHudActionSpec("Heal Party", "Heal party at Pokémon Center", Icons.Filled.Favorite, available)
      InteractionKind.MART ->
        PrimaryHudActionSpec("Open Shop", "Open Poké Mart shop", Icons.Filled.Storefront, available)
      InteractionKind.NPC ->
        PrimaryHudActionSpec("Talk", "Talk to nearby trainer", Icons.Filled.ChatBubble, available)
      InteractionKind.CHEST ->
        PrimaryHudActionSpec("Open", "Open treasure chest", Icons.Filled.Inventory2, available)
      InteractionKind.ADVENTURE_PORTAL,
      InteractionKind.PORTAL_NEXT,
      InteractionKind.PORTAL_PREV ->
        PrimaryHudActionSpec("Enter", "Enter portal", Icons.Filled.AutoAwesome, available)
      InteractionKind.HOUSE ->
        PrimaryHudActionSpec("Enter", "Enter building", Icons.Filled.Home, available)
      InteractionKind.RIVAL ->
        PrimaryHudActionSpec("Battle", "Challenge rival or boss", Icons.Filled.Bolt, available)
      InteractionKind.LEGENDARY_ALTAR ->
        PrimaryHudActionSpec("Challenge", "Interact with legendary altar", Icons.Filled.AutoAwesome, available)
      InteractionKind.SIGN ->
        PrimaryHudActionSpec("Read", "Read signpost", Icons.Filled.Info, available)
      InteractionKind.PUZZLE_SWITCH ->
        PrimaryHudActionSpec("Activate", "Activate switch", Icons.Filled.Bolt, available)
      InteractionKind.LOCKED_DOOR ->
        PrimaryHudActionSpec("Unlock", "Unlock door", Icons.Filled.Key, available)
      InteractionKind.MOVABLE_BOULDER ->
        PrimaryHudActionSpec("Push", "Push boulder", Icons.Filled.PanTool, available)
      InteractionKind.SECRET_PASSAGE ->
        PrimaryHudActionSpec("Inspect", "Inspect secret wall", Icons.Filled.Search, available)
      InteractionKind.CHECKPOINT ->
        PrimaryHudActionSpec("Checkpoint", "Activate checkpoint", Icons.Filled.Flag, available)
      InteractionKind.TALL_GRASS ->
        PrimaryHudActionSpec("Search", "Search wild tall grass", Icons.Filled.Grass, true, triggersSearchWild = true)
    }
  }
  if (isStandingInGrass) {
    return PrimaryHudActionSpec(
      label = "Search",
      contentDescription = "Search wild tall grass",
      icon = Icons.Filled.Grass,
      enabled = true,
      triggersSearchWild = true,
    )
  }
  return PrimaryHudActionSpec(
    label = "Interact",
    contentDescription = "No nearby interaction",
    icon = Icons.Filled.TouchApp,
    enabled = false,
  )
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ExplorationProgress
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass

/** Compact circular translucent navy-blue HUD button with 48.dp touch target compliance. */
@Composable
fun FloatingSecondaryCircleButton(
  icon: ImageVector,
  contentDescription: String,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 48.dp,
  iconSize: Dp = 21.dp,
  tint: Color = Color.White,
  containerColor: Color = FloatingHudColors.SecondaryBlueGlass,
  borderColor: Color = FloatingHudColors.SecondaryBlueBorder,
  showAlertDot: Boolean = false,
) {
  Box(modifier = modifier.minimumInteractiveComponentSize()) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = containerColor,
      border = BorderStroke(1.2.dp, borderColor),
      shadowElevation = 3.dp,
      modifier = Modifier.size(size).testTag(tag),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = tint,
          modifier = Modifier.size(iconSize),
        )
      }
    }
    if (showAlertDot) {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(2.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(GoldenCompass),
      )
    }
  }
}

/**
 * Compact translucent toggleable minimap widget rendered over the overworld corner,
 * with live player marker, POIs, and a quick tap to open the full World Atlas.
 */
@Composable
fun FloatingMiniMapCard(
  location: AdventureLocation,
  progress: ExplorationProgress,
  onOpenWorldMap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val rows = location.grid.size
  val cols = location.grid.firstOrNull()?.size ?: 1
  Surface(
    onClick = onOpenWorldMap,
    shape = RoundedCornerShape(12.dp),
    color = Color(0xFF0A1124).copy(alpha = 0.84f),
    border = BorderStroke(1.2.dp, GoldenCompass.copy(alpha = 0.55f)),
    shadowElevation = 4.dp,
    modifier = modifier.testTag("adv_minimap_overlay"),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(6.dp),
    ) {
      Canvas(modifier = Modifier.size(88.dp)) {
        val tw = size.width / cols.toFloat()
        val th = size.height / rows.toFloat()
        for (y in 0 until rows) {
          for (x in 0 until cols) {
            val c =
              when (location.grid[y][x]) {
                AdventureTileType.TREE -> Color(0xFF14532D)
                AdventureTileType.GRASS -> Color(0xFF22C55E).copy(alpha = 0.72f)
                AdventureTileType.WATER -> Color(0xFF0284C7)
                AdventureTileType.SAND -> Color(0xFFEBD49A)
                AdventureTileType.ROCK_WALL, AdventureTileType.SECRET_WALL -> Color(0xFF475569)
                AdventureTileType.LAVA_ROCK -> Color(0xFFEA580C)
                AdventureTileType.HOUSE, AdventureTileType.MART, AdventureTileType.SHRINE -> Color(0xFFF43F5E)
                AdventureTileType.CHEST -> GoldenCompass
                AdventureTileType.NPC -> EmeraldMeadow
                AdventureTileType.BOSS, AdventureTileType.LEGENDARY_ALTAR -> CrimsonOrb
                AdventureTileType.EXIT_PORTAL, AdventureTileType.DUNGEON_ENTRANCE -> Color(0xFFC084FC)
                else -> Color(0xFF64748B).copy(alpha = 0.55f)
              }
            drawRect(c, Offset(x * tw, y * th), Size(tw + 0.5f, th + 0.5f))
          }
        }
        val px = (progress.playerX + 0.5f) * tw
        val py = (progress.playerY + 0.5f) * th
        drawCircle(Color.Black, radius = (tw * 0.65f).coerceAtLeast(3.5f), center = Offset(px, py))
        drawCircle(Color.White, radius = (tw * 0.45f).coerceAtLeast(2.4f), center = Offset(px, py))
      }
      Spacer(modifier = Modifier.height(3.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(Icons.Filled.Map, contentDescription = null, tint = GoldenCompass, modifier = Modifier.size(11.dp))
        Text(
          text = "Atlas",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          fontWeight = FontWeight.Bold,
          color = GoldenCompass,
        )
      }
    }
  }
}

/**
 * Convenience helper for the circular compass/minimap toggle button on the map's left edge.
 */
@Composable
fun FloatingCompassToggleButton(
  expanded: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FloatingSecondaryCircleButton(
    icon = Icons.Filled.Explore,
    contentDescription = if (expanded) "Hide minimap" else "Show minimap",
    tag = "adv_minimap_toggle",
    tint = GoldenCompass,
    containerColor = if (expanded) Color(0xFF1E293B).copy(alpha = 0.90f) else FloatingHudColors.NavyGlass,
    borderColor = if (expanded) GoldenCompass.copy(alpha = 0.72f) else FloatingHudColors.NavyBorder,
    size = 48.dp,
    iconSize = 23.dp,
    onClick = onClick,
    modifier = modifier,
  )
}

/** Quick quest-log circular overlay icon helper using AutoMirrored icon. */
@Composable
fun FloatingQuestCircleButton(
  hasClaimableQuest: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FloatingSecondaryCircleButton(
    icon = Icons.AutoMirrored.Filled.Assignment,
    contentDescription = if (hasClaimableQuest) "Open quests, reward available" else "Open quest log",
    tag = "adventure_quests_button",
    tint = if (hasClaimableQuest) GoldenCompass else Color.White,
    containerColor = FloatingHudColors.NavyGlass,
    borderColor = if (hasClaimableQuest) GoldenCompass.copy(alpha = 0.7f) else FloatingHudColors.NavyBorder,
    size = 48.dp,
    iconSize = 20.dp,
    showAlertDot = hasClaimableQuest,
    onClick = onClick,
    modifier = modifier,
  )
}

/**
 * Shared top-right floating overworld control row: Zoom, Fullscreen HUD, and Tools menu.
 */
@Composable
fun FloatingMapControlsRow(
  isZoomedIn: Boolean,
  zoomTag: String,
  onToggleZoom: () -> Unit,
  immersiveMode: Boolean,
  immersiveTag: String,
  onToggleImmersive: () -> Unit,
  showTools: Boolean,
  menuTag: String,
  menuClosedDesc: String,
  menuOpenDesc: String,
  showMenuAlertDot: Boolean,
  onToggleTools: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier,
  ) {
    Surface(
      onClick = onToggleZoom,
      shape = RoundedCornerShape(50),
      color = FloatingHudColors.NavyGlass,
      border = BorderStroke(1.2.dp, FloatingHudColors.NavyBorder),
      shadowElevation = 3.dp,
      modifier = Modifier.minimumInteractiveComponentSize().testTag(zoomTag),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      ) {
        Icon(
          imageVector = if (isZoomedIn) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
          contentDescription = if (isZoomedIn) "Zoom out to full map" else "Zoom in RPG camera",
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = if (isZoomedIn) "1.4×" else "1.0×",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
      }
    }

    FloatingSecondaryCircleButton(
      icon = if (immersiveMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
      contentDescription = if (immersiveMode) "Collapse map HUD" else "Expand map",
      tag = immersiveTag,
      containerColor = FloatingHudColors.NavyGlass,
      borderColor = FloatingHudColors.NavyBorder,
      onClick = onToggleImmersive,
    )

    FloatingSecondaryCircleButton(
      icon = if (showTools) Icons.Filled.Close else Icons.Filled.MoreVert,
      contentDescription = if (showTools) menuOpenDesc else menuClosedDesc,
      tag = menuTag,
      tint = if (showMenuAlertDot && !showTools) GoldenCompass else Color.White,
      containerColor = FloatingHudColors.NavyGlass,
      borderColor =
        if (showMenuAlertDot && !showTools) GoldenCompass.copy(alpha = 0.72f)
        else FloatingHudColors.NavyBorder,
      showAlertDot = showMenuAlertDot && !showTools,
      onClick = onToggleTools,
    )
  }
}

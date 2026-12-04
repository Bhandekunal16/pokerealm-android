package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SeedCatalog
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.RegionProgressState
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TileType
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WorldZone
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.HpProgressBar
import com.example.ui.components.biomeFromWorldZone
import com.example.ui.components.drawBuildingApproachPath
import com.example.ui.components.drawBuildingYardGround
import com.example.ui.components.drawHealingPavilion
import com.example.ui.components.drawPokemonHouse
import com.example.ui.components.drawPokemonMart
import com.example.ui.components.drawRealisticTallGrass
import com.example.ui.components.drawRealisticTree
import com.example.ui.components.drawTreeGroundBase
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.world.FacingDirection
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.TrainerSpriteSheet
import com.example.world.WorldCollisionEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun WorldExploreScreen(
  trainer: TrainerProfile,
  party: List<OwnedPokemon>,
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  isOnline: Boolean,
  isSyncing: Boolean,
  immersiveMode: Boolean,
  regionProgressStates: List<RegionProgressState> =
    remember(trainer) {
      StoryProgressionEngine.buildRegionProgressStates(trainer, SeedCatalog.zones)
    },
  onMove: (dx: Int, dy: Int) -> Unit,
  onStopMoving: () -> Unit,
  onInteract: () -> Unit,
  onTapInteractiveTile: (x: Int, y: Int) -> Unit,
  onSearchGrass: () -> Unit,
  onSwitchZone: (String) -> Unit,
  onOpenMart: () -> Unit,
  onOpenSettings: () -> Unit,
  onToggleImmersive: () -> Unit,
  onChallengeBoss: (WorldZone) -> Unit,
) {
  val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(trainer, SeedCatalog.zones)
  val zone = SeedCatalog.zoneById(safeZoneId)
  val leadPokemon = party.firstOrNull { !it.isFainted } ?: party.firstOrNull()
  val resolvedRegionStates =
    regionProgressStates.ifEmpty {
      StoryProgressionEngine.buildRegionProgressStates(trainer, SeedCatalog.zones)
    }
  val currentRegionState = resolvedRegionStates.firstOrNull { it.zone.id == zone.id }
  val isBossDefeated = currentRegionState?.bossDefeated == true
  val isNextPortalLocked =
    zone.nextZoneId != null &&
      resolvedRegionStates.firstOrNull { it.zone.id == zone.nextZoneId }?.isUnlocked != true

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Top RPG HUD Card
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.img_world_biome),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.16f,
            modifier = Modifier.matchParentSize(),
          )
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = zone.name,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = zone.subtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ConnectivityBadge(isOnline = isOnline, isSyncing = isSyncing)
                IconButton(
                  onClick = onToggleImmersive,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("immersive_toggle"),
                ) {
                  Icon(
                    imageVector =
                      if (immersiveMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                    contentDescription = "Toggle fullscreen",
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
                IconButton(
                  onClick = onOpenSettings,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("world_settings_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (leadPokemon != null) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Lead: ${leadPokemon.displayName} Lv.${leadPokemon.level}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  HpProgressBar(
                    currentHp = leadPokemon.currentHp,
                    maxHp = leadPokemon.maxHp,
                    height = 8.dp,
                    showLabel = true,
                  )
                }
              }
              Spacer(modifier = Modifier.width(14.dp))
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldenCompass.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.5f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = "PokéCoins",
                    tint = GoldenCompass,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "${trainer.coins}",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldenCompass,
                  )
                }
              }
            }
          }
        }
      }

      // Sequential Classic Story Region Selector (Unlocked / Locked / Completed)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Story Regions",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = EmeraldMeadow.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "${trainer.badges}/${resolvedRegionStates.size} Badges",
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldMeadow,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        resolvedRegionStates.forEach { regionState ->
          StoryRegionCard(
            regionState = regionState,
            isSelected = regionState.zone.id == zone.id,
            onClick = { onSwitchZone(regionState.zone.id) },
          )
        }
      }

      // Interactive 2D RPG Map Grid with Animated Trainer Sprite
      WorldTileGridCanvas(
        zone = zone,
        playerX = trainer.playerX,
        playerY = trainer.playerY,
        characterState = characterState,
        nearbyInteraction = nearbyInteraction,
        isBossDefeated = isBossDefeated,
        isNextPortalLocked = isNextPortalLocked,
        onTapTile = { tx, ty ->
          val dx = tx - trainer.playerX
          val dy = ty - trainer.playerY
          val isAdjacentInteractive =
            (abs(dx) + abs(dy) == 1) &&
              WorldCollisionEngine.isWithinBounds(zone, tx, ty) &&
              !WorldCollisionEngine.isTileWalkable(zone.grid[ty][tx]) &&
              zone.grid[ty][tx] in setOf(TileType.SHRINE, TileType.MART, TileType.HOUSE, TileType.NPC_RIVAL, TileType.SIGN)

          when {
            dx == 0 && dy == 0 -> onInteract()
            isAdjacentInteractive -> onTapInteractiveTile(tx, ty)
            abs(dx) >= abs(dy) -> onMove(if (dx > 0) 1 else -1, 0)
            else -> onMove(0, if (dy > 0) 1 else -1)
          }
        },
      )

      // Map Legend Strip
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LegendChip(color = Color(0xFF2E8B57), label = "Tall Grass (Wild)")
        LegendChip(color = Color(0xFFDC2626), label = "House (Enter)")
        LegendChip(color = EmeraldMeadow, label = "Shrine (Heal)")
        LegendChip(color = SapphireSky, label = "Mart (Shop)")
        LegendChip(color = CrimsonOrb, label = "Rival (Badge)")
        LegendChip(color = GoldenCompass, label = "Portal / Sign")
      }

      // Ergonomic Touch D-Pad (with Press & Hold Continuous Movement) + Responsive Single-Line Action Buttons
      BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        val isCompactWidth = maxWidth < 460.dp

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (isCompactWidth) {
            SearchTallGrassButton(
              onClick = onSearchGrass,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              HoldableDPadButton(
                icon = Icons.Filled.KeyboardArrowUp,
                description = "Walk Up",
                tag = "dpad_up",
                onStep = { onMove(0, -1) },
                onRelease = onStopMoving,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HoldableDPadButton(
                  icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  description = "Walk Left",
                  tag = "dpad_left",
                  onStep = { onMove(-1, 0) },
                  onRelease = onStopMoving,
                )
                Box(
                  modifier =
                    Modifier.size(50.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.surfaceVariant),
                  contentAlignment = Alignment.Center,
                ) {
                  Box(
                    modifier =
                      Modifier.size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                  )
                }
                HoldableDPadButton(
                  icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  description = "Walk Right",
                  tag = "dpad_right",
                  onStep = { onMove(1, 0) },
                  onRelease = onStopMoving,
                )
              }
              HoldableDPadButton(
                icon = Icons.Filled.KeyboardArrowDown,
                description = "Walk Down",
                tag = "dpad_down",
                onStep = { onMove(0, 1) },
                onRelease = onStopMoving,
              )
            }

            Column(
              modifier = Modifier.weight(1f).padding(start = 16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (!isCompactWidth) {
                SearchTallGrassButton(
                  onClick = onSearchGrass,
                  modifier = Modifier.fillMaxWidth(),
                )
              }

              Button(
                onClick = onInteract,
                enabled = nearbyInteraction != null,
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("interact_a_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = nearbyInteraction?.label ?: "Interact",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Button(
                onClick = onOpenMart,
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("quick_mart_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Storefront,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Poké Mart",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Button(
                onClick = { onChallengeBoss(zone) },
                enabled = !isBossDefeated,
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("challenge_boss_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = GoldenCompass.copy(alpha = 0.22f),
                    contentColor = GoldenCompass,
                    disabledContainerColor = EmeraldMeadow.copy(alpha = 0.16f),
                    disabledContentColor = EmeraldMeadow,
                  ),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = if (isBossDefeated) Icons.Filled.CheckCircle else Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text =
                      if (isBossDefeated) {
                        "${currentRegionState?.badgeName ?: "Badge"} Earned • Cleared"
                      } else {
                        "Battle ${zone.bossTrainerName} (Lv.${zone.bossLevel})"
                      },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SearchTallGrassButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    modifier = modifier.defaultMinSize(minHeight = 52.dp).testTag("search_grass_button"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    shape = MaterialTheme.shapes.medium,
    colors =
      ButtonDefaults.buttonColors(
        containerColor = EmeraldMeadow,
        contentColor = Color(0xFF06201D),
      ),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.Grass,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Search Tall Grass",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun HoldableDPadButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  description: String,
  tag: String,
  onStep: () -> Unit,
  onRelease: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val currentStep by rememberUpdatedState(onStep)
  val currentRelease by rememberUpdatedState(onRelease)
  var isPressed by remember { mutableStateOf(false) }

  Surface(
    shape = CircleShape,
    color =
      if (isPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
      else MaterialTheme.colorScheme.surfaceVariant,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      ),
    modifier =
      Modifier.size(52.dp)
        .minimumInteractiveComponentSize()
        .testTag(tag)
        .pointerInput(Unit) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            isPressed = true
            val repeatJob =
              scope.launch {
                currentStep()
                delay(200L)
                while (true) {
                  currentStep()
                  delay(165L)
                }
              }
            waitForUpOrCancellation()
            repeatJob.cancel()
            isPressed = false
            currentRelease()
          }
        },
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = description,
        tint = if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(28.dp),
      )
    }
  }
}

@Composable
private fun LegendChip(color: Color, label: String) {
  Row(
    modifier =
      Modifier.clip(RoundedCornerShape(50))
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun StoryRegionCard(
  regionState: RegionProgressState,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val borderColor =
    when {
      !regionState.isUnlocked -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
      isSelected -> CrimsonOrb
      regionState.isCompleted -> EmeraldMeadow.copy(alpha = 0.72f)
      else -> SapphireSky.copy(alpha = 0.72f)
    }
  val containerColor =
    when {
      !regionState.isUnlocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
      isSelected -> CrimsonOrb.copy(alpha = 0.14f)
      regionState.isCompleted -> EmeraldMeadow.copy(alpha = 0.10f)
      else -> MaterialTheme.colorScheme.surface
    }
  val statusColor =
    when {
      !regionState.isUnlocked -> MaterialTheme.colorScheme.onSurfaceVariant
      regionState.isCompleted -> EmeraldMeadow
      isSelected -> CrimsonOrb
      else -> SapphireSky
    }

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(if (isSelected) 1.75.dp else 1.dp, borderColor),
    modifier =
      Modifier.width(184.dp)
        .defaultMinSize(minHeight = 72.dp)
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("zone_chip_${regionState.zone.id}"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = regionState.zone.name,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color =
            if (regionState.isUnlocked) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        when {
          !regionState.isUnlocked ->
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "Locked region",
              tint = statusColor,
              modifier = Modifier.size(16.dp).testTag("zone_lock_${regionState.zone.id}"),
            )
          regionState.isCompleted ->
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = "Completed region",
              tint = EmeraldMeadow,
              modifier = Modifier.size(16.dp).testTag("zone_completed_${regionState.zone.id}"),
            )
          else ->
            Icon(
              imageVector = Icons.Filled.Explore,
              contentDescription = "Unlocked region",
              tint = statusColor,
              modifier = Modifier.size(16.dp),
            )
        }
      }

      val statusLabel =
        when {
          !regionState.isUnlocked -> regionState.unlockRequirementLabel ?: "Complete previous region"
          regionState.isCompleted -> "${regionState.badgeName} Earned"
          isSelected -> "Exploring • ${regionState.badgeName}"
          else -> "Unlocked • ${regionState.badgeName}"
        }
      Text(
        text = statusLabel,
        style = MaterialTheme.typography.labelSmall,
        color = statusColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun WorldTileGridCanvas(
  zone: WorldZone,
  playerX: Int,
  playerY: Int,
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  isBossDefeated: Boolean = false,
  isNextPortalLocked: Boolean = false,
  onTapTile: (Int, Int) -> Unit,
) {
  val rows = zone.grid.size
  val cols = zone.grid.firstOrNull()?.size ?: 10

  val animPlayerX by animateFloatAsState(
    targetValue = playerX.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "player_x",
  )
  val animPlayerY by animateFloatAsState(
    targetValue = playerY.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "player_y",
  )

  val shimmer = rememberInfiniteTransition(label = "world_idle")
  val pulseAlpha by shimmer.animateFloat(
    initialValue = 0.55f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
    label = "pulse_alpha",
  )
  val idleBobPx by shimmer.animateFloat(
    initialValue = 0f,
    targetValue = -2.2f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    label = "idle_bob",
  )
  val windSway by shimmer.animateFloat(
    initialValue = -1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "wind_sway",
  )

  val biome = remember(zone.id) { biomeFromWorldZone(zone.id) }
  val pathColor =
    when (zone.id) {
      "sapphire_coast" -> Color(0xFFE7D3A3)
      "mystic_ruins" -> Color(0xFF3E3B59)
      "ember_ridge" -> Color(0xFF472D2B)
      else -> Color(0xFF4E6E58)
    }
  val grassBaseColor =
    when (zone.id) {
      "sapphire_coast" -> Color(0xFF287D4E)
      "mystic_ruins" -> Color(0xFF2C6B5E)
      "ember_ridge" -> Color(0xFF5E3929)
      else -> Color(0xFF267347)
    }

  Card(
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
  ) {
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .testTag("world_map_canvas")
          .pointerInput(rows, cols) {
            detectTapGestures { offset ->
              val tileW = size.width / cols.toFloat()
              val tileH = size.height / rows.toFloat()
              val tx = floor(offset.x / tileW).toInt().coerceIn(0, cols - 1)
              val ty = floor(offset.y / tileH).toInt().coerceIn(0, rows - 1)
              onTapTile(tx, ty)
            }
          }
    ) {
      val tileW = size.width / cols.toFloat()
      val tileH = size.height / rows.toFloat()
      val buildingTiles = setOf(TileType.HOUSE, TileType.MART, TileType.SHRINE)

      // PASS 1: Ground Terrain, Yards, Cobblestone Pathways, Water & Tall Grass
      for (y in 0 until rows) {
        for (x in 0 until cols) {
          val tile = zone.grid[y][x]
          val left = x * tileW
          val top = y * tileH
          when {
            tile == TileType.TREE -> {
              drawTreeGroundBase(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                biome = biome,
                pathColor = pathColor,
                grassColor = grassBaseColor,
              )
            }
            tile in buildingTiles -> {
              drawBuildingYardGround(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                biome = biome,
                pathColor = pathColor,
                grassColor = grassBaseColor,
              )
            }
            else -> {
              val baseColor =
                when (tile) {
                  TileType.GRASS -> grassBaseColor
                  TileType.WATER -> Color(0xFF1D6FA5)
                  TileType.PORTAL_NEXT, TileType.PORTAL_PREV -> Color(0xFF4E3D1E)
                  else -> pathColor
                }
              drawRect(
                color = baseColor,
                topLeft = Offset(left, top),
                size = Size(tileW + 0.5f, tileH + 0.5f),
              )
            }
          }

          when (tile) {
            TileType.GRASS -> {
              drawRealisticTallGrass(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                tileX = x,
                tileY = y,
                biome = biome,
                baseGrassColor = grassBaseColor,
                windSway = windSway,
              )
            }
            TileType.WATER -> {
              drawLine(
                color = Color(0xFF7DD3FC).copy(alpha = pulseAlpha * 0.75f),
                start = Offset(left + tileW * 0.2f, top + tileH * 0.42f),
                end = Offset(left + tileW * 0.8f, top + tileH * 0.42f),
                strokeWidth = 3f,
              )
              drawLine(
                color = Color(0xFFBAE6FD).copy(alpha = pulseAlpha * 0.5f),
                start = Offset(left + tileW * 0.3f, top + tileH * 0.68f),
                end = Offset(left + tileW * 0.7f, top + tileH * 0.68f),
                strokeWidth = 2.5f,
              )
            }
            TileType.PORTAL_NEXT -> {
              if (isNextPortalLocked) {
                drawCircle(
                  color = Color(0xFF64748B).copy(alpha = 0.72f),
                  radius = tileW * 0.28f,
                  center = Offset(left + tileW / 2f, top + tileH / 2f),
                )
                drawCircle(
                  color = Color(0xFFF59E0B).copy(alpha = 0.65f),
                  radius = tileW * 0.14f,
                  center = Offset(left + tileW / 2f, top + tileH / 2f),
                )
              } else {
                drawCircle(
                  color = GoldenCompass.copy(alpha = pulseAlpha),
                  radius = tileW * 0.30f,
                  center = Offset(left + tileW / 2f, top + tileH / 2f),
                )
                drawCircle(
                  color = Color.White.copy(alpha = 0.85f),
                  radius = tileW * 0.13f,
                  center = Offset(left + tileW / 2f, top + tileH / 2f),
                )
              }
            }
            TileType.PORTAL_PREV -> {
              drawCircle(
                color = GoldenCompass.copy(alpha = pulseAlpha),
                radius = tileW * 0.30f,
                center = Offset(left + tileW / 2f, top + tileH / 2f),
              )
              drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = tileW * 0.13f,
                center = Offset(left + tileW / 2f, top + tileH / 2f),
              )
            }
            TileType.PATH -> {
              val hasN = y > 0 && zone.grid[y - 1][x] in buildingTiles
              val hasS = y + 1 < rows && zone.grid[y + 1][x] in buildingTiles
              val hasE = x + 1 < cols && zone.grid[y][x + 1] in buildingTiles
              val hasW = x > 0 && zone.grid[y][x - 1] in buildingTiles
              if (hasN || hasS || hasE || hasW) {
                drawBuildingApproachPath(
                  left = left,
                  top = top,
                  tileW = tileW,
                  tileH = tileH,
                  pathColor = pathColor,
                  hasBuildingNorth = hasN,
                  hasBuildingSouth = hasS,
                  hasBuildingEast = hasE,
                  hasBuildingWest = hasW,
                )
              } else {
                drawCircle(
                  color = Color.White.copy(alpha = 0.08f),
                  radius = 2.5f,
                  center = Offset(left + tileW * 0.5f, top + tileH * 0.5f),
                )
              }
            }
            else -> Unit
          }
        }
      }

      // PASS 2: Y-Sorted 2.5D Structures, Houses, Trees, NPCs & Player Sprite
      val playerDepthRow = animPlayerY.roundToInt().coerceIn(0, rows - 1)
      val bob = if (characterState.isMoving) 0f else idleBobPx

      for (y in 0 until rows) {
        for (x in 0 until cols) {
          val tile = zone.grid[y][x]
          val left = x * tileW
          val top = y * tileH
          val isTargetHighlighted =
            nearbyInteraction != null && nearbyInteraction.tileX == x && nearbyInteraction.tileY == y

          when (tile) {
            TileType.TREE -> {
              drawRealisticTree(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                tileX = x,
                tileY = y,
                biome = biome,
                windSway = windSway,
              )
            }
            TileType.HOUSE -> {
              drawPokemonHouse(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                tileY = y,
                biome = biome,
                windSway = windSway,
                pulseAlpha = pulseAlpha,
                isNightOrDusk = false,
                isEntranceHighlighted = isTargetHighlighted,
              )
            }
            TileType.MART -> {
              drawPokemonMart(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                tileY = y,
                isNightOrDusk = false,
                pulseAlpha = pulseAlpha,
                isHighlighted = isTargetHighlighted,
              )
            }
            TileType.SHRINE -> {
              drawHealingPavilion(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                tileY = y,
                pulseAlpha = pulseAlpha,
                isHighlighted = isTargetHighlighted,
              )
            }
            TileType.NPC_RIVAL -> {
              TrainerSpriteSheet.drawCharacterFrame(
                drawScope = this,
                sheet = TrainerSpriteSheet.rivalSheet,
                direction = FacingDirection.DOWN,
                frameCol = 0,
                tileLeft = left,
                tileTop = top,
                tileWidth = tileW,
                tileHeight = tileH,
                bobOffsetY = idleBobPx * 0.6f,
              )
              if (isBossDefeated) {
                val badgeCenter = Offset(left + tileW * 0.78f, top + tileH * 0.22f)
                drawCircle(
                  color = EmeraldMeadow,
                  radius = tileW * 0.14f,
                  center = badgeCenter,
                )
                drawCircle(
                  color = Color.White,
                  radius = tileW * 0.06f,
                  center = badgeCenter,
                )
              }
            }
            TileType.SIGN -> {
              drawRect(
                color = Color(0xFF78350F),
                topLeft = Offset(left + tileW * 0.44f, top + tileH * 0.58f),
                size = Size(tileW * 0.12f, tileH * 0.30f),
              )
              drawRoundRect(
                color = Color(0xFFD97706),
                topLeft = Offset(left + tileW * 0.20f, top + tileH * 0.22f),
                size = Size(tileW * 0.60f, tileH * 0.40f),
                cornerRadius = CornerRadius(4f, 4f),
              )
            }
            else -> Unit
          }

          if (isTargetHighlighted && tile != TileType.GRASS && tile != TileType.HOUSE) {
            drawRoundRect(
              color = GoldenCompass.copy(alpha = pulseAlpha * 0.7f),
              topLeft = Offset(left + 2f, top + 2f),
              size = Size(tileW - 4f, tileH - 4f),
              cornerRadius = CornerRadius(6f, 6f),
              style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f),
            )
          }
        }

        if (y == playerDepthRow) {
          TrainerSpriteSheet.drawCharacterFrame(
            drawScope = this,
            sheet = TrainerSpriteSheet.playerSheet,
            direction = characterState.facing,
            frameCol = characterState.currentSpriteCol,
            tileLeft = animPlayerX * tileW,
            tileTop = animPlayerY * tileH,
            tileWidth = tileW,
            tileHeight = tileH,
            bobOffsetY = bob,
          )
        }
      }
    }
  }
}

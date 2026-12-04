package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ChestRarity
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WeatherState
import com.example.domain.world.EnvironmentalModifiers
import com.example.domain.world.GameClockState
import com.example.domain.world.NpcAvailability
import com.example.domain.world.periodDisplayName
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.HpProgressBar
import com.example.ui.components.biomeFromAdventureEnvironment
import com.example.ui.components.drawBuildingApproachPath
import com.example.ui.components.drawBuildingYardGround
import com.example.ui.components.drawChestGroundBase
import com.example.ui.components.drawHealingPavilion
import com.example.ui.components.drawPokemonHouse
import com.example.ui.components.drawPokemonMart
import com.example.ui.components.drawRealisticTallGrass
import com.example.ui.components.drawRealisticTree
import com.example.ui.components.drawTreasureChest
import com.example.ui.components.drawTreeGroundBase
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.WorldExplorationMode
import com.example.world.AdventureWorldEngine
import com.example.world.FacingDirection
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.TrainerSpriteSheet
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun WorldModeSwitcherBar(
  selectedMode: WorldExplorationMode,
  onSelectMode: (WorldExplorationMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      WorldExplorationMode.entries.forEach { mode ->
        val selected = selectedMode == mode
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 40.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelectMode(mode) }
              .testTag("world_mode_${mode.name.lowercase()}"),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
              text = mode.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color =
                if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
fun AdventureExploreView(
  trainer: TrainerProfile,
  party: List<OwnedPokemon>,
  location: AdventureLocation,
  totalLocationsCount: Int,
  hasClaimableQuest: Boolean,
  progress: ExplorationProgress,
  timeOfDay: TimeOfDay,
  clockState: GameClockState,
  environmentalModifiers: EnvironmentalModifiers? = null,
  npcAvailabilityById: Map<String, NpcAvailability> = emptyMap(),
  encounterPreviewNames: List<String> = emptyList(),
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  openingChest: AdventureViewModel.OpeningChestState? = null,
  isOnline: Boolean,
  isSyncing: Boolean,
  immersiveMode: Boolean,
  onMove: (dx: Int, dy: Int) -> Unit,
  onStopMoving: () -> Unit,
  onInteract: () -> Unit,
  onTapTile: (Int, Int) -> Unit,
  onSearchArea: () -> Unit,
  onOpenWorldMap: () -> Unit,
  onOpenQuestLog: () -> Unit,
  onRefreshClock: () -> Unit,
  onOpenMart: () -> Unit,
  onOpenSettings: () -> Unit,
  onToggleImmersive: () -> Unit,
) {
  val leadPokemon = party.firstOrNull { !it.isFainted } ?: party.firstOrNull()
  val envAccent = environmentAccentColor(location.environment)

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
      // Top Adventure HUD Card
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, envAccent.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = location.name,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = location.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              ConnectivityBadge(isOnline = isOnline, isSyncing = isSyncing)
              IconButton(
                onClick = onToggleImmersive,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("adv_immersive_toggle"),
              ) {
                Icon(
                  imageVector =
                    if (immersiveMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                  contentDescription = "Toggle fullscreen",
                )
              }
              IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("adv_settings_button"),
              ) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings")
              }
            }
          }

          // Environment + Weather + Time-of-Day + Keys strip
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            HudStatusBadge(
              label =
                if (location.isDungeon) "${location.environment.label} ${location.stageNumber}/${location.totalStages}"
                else location.environment.label,
              tint = envAccent,
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = GoldenCompass.copy(alpha = 0.16f),
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .clickable(onClick = onRefreshClock)
                  .testTag("time_of_day_chip"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector =
                    if (timeOfDay == TimeOfDay.NIGHT || timeOfDay == TimeOfDay.DUSK) Icons.Filled.Brightness4
                    else Icons.Filled.WbSunny,
                  contentDescription = null,
                  tint = GoldenCompass,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = clockState.formattedClockLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldenCompass,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
            HudStatusBadge(
              label = "${progress.currentWeather.label} (${progress.weatherRemainingMinutes}m)",
              tint = SapphireSky,
            )
            HudStatusBadge(
              label = "Atlas ${progress.discoveredLocationIds.size}/$totalLocationsCount",
              tint = EmeraldMeadow,
            )
            if (progress.collectedKeys.isNotEmpty()) {
              Surface(
                shape = RoundedCornerShape(50),
                color = CrimsonOrb.copy(alpha = 0.18f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(Icons.Filled.Key, contentDescription = null, tint = CrimsonOrb, modifier = Modifier.size(13.dp))
                  Text("${progress.collectedKeys.size} Key", style = MaterialTheme.typography.labelSmall, color = CrimsonOrb)
                }
              }
            }
          }

          // Subtle live world condition & active encounter context line
          if (environmentalModifiers != null || encounterPreviewNames.isNotEmpty()) {
            val previewText =
              if (encounterPreviewNames.isNotEmpty()) {
                "Spotted: ${encounterPreviewNames.joinToString(", ")}"
              } else {
                "No wild sightings right now"
              }
            val envText = environmentalModifiers?.effectSummary ?: ""
            Text(
              text = if (envText.isNotBlank()) "$envText  •  $previewText" else previewText,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("adv_environment_summary"),
            )
          }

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
                )
                Spacer(modifier = Modifier.height(3.dp))
                HpProgressBar(
                  currentHp = leadPokemon.currentHp,
                  maxHp = leadPokemon.maxHp,
                  height = 8.dp,
                  showLabel = true,
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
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
                Icon(Icons.Filled.MonetizationOn, contentDescription = "PokéCoins", tint = GoldenCompass, modifier = Modifier.size(16.dp))
                Text("${trainer.coins}", style = MaterialTheme.typography.labelLarge, color = GoldenCompass)
              }
            }
          }

          // Quick World Map & Quest Log buttons
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onOpenWorldMap,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).testTag("adventure_map_button"),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
              Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("World Map", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = onOpenQuestLog,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).testTag("adventure_quests_button"),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              border =
                BorderStroke(
                  1.dp,
                  if (hasClaimableQuest) GoldenCompass else MaterialTheme.colorScheme.outline,
                ),
            ) {
              Icon(
                Icons.Filled.Assignment,
                contentDescription = null,
                tint = if (hasClaimableQuest) GoldenCompass else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (hasClaimableQuest) "Quests (!)" else "Quests",
                color = if (hasClaimableQuest) GoldenCompass else MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Interactive 2D Adventure Map Grid
      AdventureTileGridCanvas(
        location = location,
        progress = progress,
        timeOfDay = timeOfDay,
        npcAvailabilityById = npcAvailabilityById,
        characterState = characterState,
        nearbyInteraction = nearbyInteraction,
        openingChest = openingChest,
        onTapTile = onTapTile,
      )

      // Compact Interactive Legend
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HudStatusBadge("House", Color(0xFFDC2626))
        HudStatusBadge("Chest", GoldenCompass)
        HudStatusBadge("Switch/Puzzle", SapphireSky)
        HudStatusBadge("NPC Quest", EmeraldMeadow)
        HudStatusBadge("Portal/Stage", Color(0xFFC084FC))
        HudStatusBadge("Boss/Guardian", CrimsonOrb)
      }

      // Ergonomic Touch D-Pad + Contextual Adventure Action Stack
      BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        val isCompactWidth = maxWidth < 460.dp

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (isCompactWidth) {
            SearchAdventureAreaButton(onClick = onSearchArea, modifier = Modifier.fillMaxWidth())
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
                tag = "adv_dpad_up",
                onStep = { onMove(0, -1) },
                onRelease = onStopMoving,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HoldableDPadButton(
                  icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  description = "Walk Left",
                  tag = "adv_dpad_left",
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
                  Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = null,
                    tint = envAccent,
                    modifier = Modifier.size(20.dp),
                  )
                }
                HoldableDPadButton(
                  icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  description = "Walk Right",
                  tag = "adv_dpad_right",
                  onStep = { onMove(1, 0) },
                  onRelease = onStopMoving,
                )
              }
              HoldableDPadButton(
                icon = Icons.Filled.KeyboardArrowDown,
                description = "Walk Down",
                tag = "adv_dpad_down",
                onStep = { onMove(0, 1) },
                onRelease = onStopMoving,
              )
            }

            Column(
              modifier = Modifier.weight(1f).padding(start = 16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (!isCompactWidth) {
                SearchAdventureAreaButton(onClick = onSearchArea, modifier = Modifier.fillMaxWidth())
              }

              Button(
                onClick = onInteract,
                enabled = nearbyInteraction != null && openingChest == null,
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("adv_interact_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
              ) {
                Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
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

              Button(
                onClick = onOpenMart,
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("adv_mart_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
              ) {
                Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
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
          }
        }
      }
    }
  }
}

@Composable
private fun SearchAdventureAreaButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    modifier = modifier.defaultMinSize(minHeight = 50.dp).testTag("adv_search_area_button"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    shape = MaterialTheme.shapes.medium,
    colors =
      ButtonDefaults.buttonColors(
        containerColor = EmeraldMeadow,
        contentColor = Color(0xFF06201D),
      ),
  ) {
    Icon(Icons.Filled.Grass, contentDescription = null, modifier = Modifier.size(20.dp))
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = "Search Wild Area",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun HudStatusBadge(label: String, tint: Color) {
  Surface(
    shape = RoundedCornerShape(50),
    color = tint.copy(alpha = 0.16f),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = tint,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun AdventureTileGridCanvas(
  location: AdventureLocation,
  progress: ExplorationProgress,
  timeOfDay: TimeOfDay,
  npcAvailabilityById: Map<String, NpcAvailability> = emptyMap(),
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  openingChest: AdventureViewModel.OpeningChestState? = null,
  onTapTile: (Int, Int) -> Unit,
) {
  val rows = location.grid.size
  val cols = location.grid.firstOrNull()?.size ?: 10

  val animPlayerX by animateFloatAsState(
    targetValue = progress.playerX.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "adv_player_x",
  )
  val animPlayerY by animateFloatAsState(
    targetValue = progress.playerY.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "adv_player_y",
  )

  val chestOpenAnim = remember { Animatable(0f) }
  LaunchedEffect(openingChest?.treasureId) {
    if (openingChest != null) {
      chestOpenAnim.snapTo(0f)
      chestOpenAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
      )
    } else {
      chestOpenAnim.snapTo(0f)
    }
  }

  val shimmer = rememberInfiniteTransition(label = "adv_idle")
  val pulseAlpha by shimmer.animateFloat(
    initialValue = 0.5f,
    targetValue = 0.98f,
    animationSpec = infiniteRepeatable(tween(1050), RepeatMode.Reverse),
    label = "adv_pulse",
  )
  val idleBobPx by shimmer.animateFloat(
    initialValue = 0f,
    targetValue = -2.2f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    label = "adv_bob",
  )
  val windSway by shimmer.animateFloat(
    initialValue = -1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "adv_wind_sway",
  )
  val particlePhase =
    if (progress.currentWeather != WeatherState.CLEAR) {
      val weatherPhase by
        shimmer.animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
          label = "adv_particle_phase",
        )
      weatherPhase
    } else {
      0f
    }

  val biome = remember(location.environment) { biomeFromAdventureEnvironment(location.environment) }
  val (pathColor, grassColor, obstacleColor) =
    when (location.environment) {
      AdventureEnvironmentType.FOREST, AdventureEnvironmentType.HIDDEN_VILLAGE ->
        Triple(Color(0xFF4A6B53), Color(0xFF236E43), Color(0xFF133B27))
      AdventureEnvironmentType.BEACH, AdventureEnvironmentType.ISLAND ->
        Triple(Color(0xFFDCC48E), Color(0xFF2E8555), Color(0xFF1D6FA5))
      AdventureEnvironmentType.CAVE, AdventureEnvironmentType.UNDERGROUND_TUNNEL ->
        Triple(Color(0xFF393E4F), Color(0xFF4F467A), Color(0xFF1F2330))
      AdventureEnvironmentType.MOUNTAIN ->
        Triple(Color(0xFF546375), Color(0xFF3B7A72), Color(0xFF2B3542))
      AdventureEnvironmentType.ANCIENT_RUINS ->
        Triple(Color(0xFF4B435E), Color(0xFF3B6B5E), Color(0xFF2B253A))
      AdventureEnvironmentType.ABANDONED_LAB ->
        Triple(Color(0xFF3D4B5C), Color(0xFF2A7A78), Color(0xFF1E293B))
      AdventureEnvironmentType.LEGENDARY_SHRINE ->
        Triple(Color(0xFF472E35), Color(0xFF8C3B2B), Color(0xFF2A181D))
    }

  Card(
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(2.dp, environmentAccentColor(location.environment).copy(alpha = 0.7f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
  ) {
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .testTag("adventure_map_canvas")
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
      val buildingTiles = setOf(AdventureTileType.HOUSE, AdventureTileType.MART, AdventureTileType.SHRINE)
      val isNightOrDusk = timeOfDay == TimeOfDay.DUSK || timeOfDay == TimeOfDay.NIGHT

      // PASS 1: Ground Terrain, Building Yards, Cobblestone Pathways & Flat Floor Props
      for (y in 0 until rows) {
        for (x in 0 until cols) {
          val tile = location.grid[y][x]
          val left = x * tileW
          val top = y * tileH
          val cx = left + tileW / 2f
          val cy = top + tileH / 2f

          val solvedAtTile =
            AdventureWorldEngine.findPuzzleAffectingTile(location, x, y)?.id in progress.solvedPuzzleIds

          when {
            tile == AdventureTileType.TREE -> {
              drawTreeGroundBase(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                biome = biome,
                pathColor = pathColor,
                grassColor = grassColor,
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
                grassColor = grassColor,
              )
            }
            else -> {
              val baseBg =
                when (tile) {
                  AdventureTileType.GRASS -> grassColor
                  AdventureTileType.SAND -> Color(0xFFE7D3A3)
                  AdventureTileType.TREE -> obstacleColor
                  AdventureTileType.WATER -> Color(0xFF1D6FA5)
                  AdventureTileType.ROCK_WALL -> Color(0xFF232836)
                  AdventureTileType.LAVA_ROCK -> Color(0xFF3A1D1B)
                  AdventureTileType.DUNGEON_ENTRANCE,
                  AdventureTileType.EXIT_PORTAL -> Color(0xFF33264D)
                  AdventureTileType.LEGENDARY_ALTAR -> Color(0xFF38212D)
                  else -> pathColor
                }

              drawRect(color = baseBg, topLeft = Offset(left, top), size = Size(tileW + 0.5f, tileH + 0.5f))
            }
          }

          when (tile) {
            AdventureTileType.PATH -> {
              val hasN = y > 0 && location.grid[y - 1][x] in buildingTiles
              val hasS = y + 1 < rows && location.grid[y + 1][x] in buildingTiles
              val hasE = x + 1 < cols && location.grid[y][x + 1] in buildingTiles
              val hasW = x > 0 && location.grid[y][x - 1] in buildingTiles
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
              }
            }
            AdventureTileType.GRASS -> {
              drawRealisticTallGrass(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                tileX = x,
                tileY = y,
                biome = biome,
                baseGrassColor = grassColor,
                windSway = windSway,
              )
            }
            AdventureTileType.LAVA_ROCK -> {
              drawCircle(Color(0xFFF97316).copy(alpha = pulseAlpha * 0.75f), tileW * 0.28f, Offset(cx, cy))
              drawCircle(Color(0xFFFACC15).copy(alpha = pulseAlpha * 0.65f), tileW * 0.12f, Offset(cx, cy))
            }
            AdventureTileType.WATER -> {
              drawLine(Color(0xFF7DD3FC).copy(alpha = pulseAlpha * 0.75f), Offset(left + tileW * 0.2f, top + tileH * 0.42f), Offset(left + tileW * 0.8f, top + tileH * 0.42f), 3f)
              drawLine(Color(0xFFBAE6FD).copy(alpha = pulseAlpha * 0.5f), Offset(left + tileW * 0.3f, top + tileH * 0.68f), Offset(left + tileW * 0.7f, top + tileH * 0.68f), 2.5f)
            }
            AdventureTileType.SWITCH -> {
              drawCircle(if (solvedAtTile) EmeraldMeadow else SapphireSky.copy(alpha = pulseAlpha), tileW * 0.30f, Offset(cx, cy))
              drawCircle(Color.White, tileW * 0.13f, Offset(cx, cy))
            }
            AdventureTileType.CHECKPOINT -> {
              drawCircle(Color(0xFF06B6D4).copy(alpha = pulseAlpha), tileW * 0.32f, Offset(cx, cy))
              drawCircle(Color.White, tileW * 0.14f, Offset(cx, cy))
            }
            AdventureTileType.DUNGEON_ENTRANCE,
            AdventureTileType.EXIT_PORTAL -> {
              drawCircle(Color(0xFFC084FC).copy(alpha = pulseAlpha), tileW * 0.34f, Offset(cx, cy), style = Stroke(5f))
              drawCircle(GoldenCompass.copy(alpha = 0.85f), tileW * 0.18f, Offset(cx, cy))
            }
            AdventureTileType.LEGENDARY_ALTAR -> {
              val caught =
                location.legendarySpeciesId != null &&
                  location.legendarySpeciesId in progress.caughtLegendaryIds
              drawCircle(
                color = (if (caught) Color(0xFF64748B) else GoldenCompass).copy(alpha = pulseAlpha),
                radius = tileW * 0.36f,
                center = Offset(cx, cy),
              )
              if (!caught) {
                drawCircle(CrimsonOrb, tileW * 0.18f, Offset(cx, cy))
              }
            }
            AdventureTileType.CHEST -> {
              val treasure = location.treasures.firstOrNull { it.x == x && it.y == y }
              val opened = treasure != null && treasure.id in progress.collectedTreasureIds
              val isSealed =
                treasure?.requiresPuzzleId != null &&
                  treasure.requiresPuzzleId !in progress.solvedPuzzleIds
              val isChestHighlighted =
                nearbyInteraction != null && nearbyInteraction.tileX == x && nearbyInteraction.tileY == y
              drawChestGroundBase(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                rarity = treasure?.rarity ?: ChestRarity.COMMON,
                opened = opened,
                isSealed = isSealed,
                isHighlighted = isChestHighlighted && !opened,
                pulseAlpha = pulseAlpha,
              )
            }
            else -> Unit
          }
        }
      }

      // PASS 2: Y-Sorted 2.5D Structures, Houses, Trees, Props, NPCs & Player Sprite
      val playerDepthRow = animPlayerY.roundToInt().coerceIn(0, rows - 1)
      val bob = if (characterState.isMoving) 0f else idleBobPx

      for (y in 0 until rows) {
        for (x in 0 until cols) {
          val tile = location.grid[y][x]
          val left = x * tileW
          val top = y * tileH
          val cx = left + tileW / 2f
          val cy = top + tileH / 2f

          val solvedAtTile =
            AdventureWorldEngine.findPuzzleAffectingTile(location, x, y)?.id in progress.solvedPuzzleIds
          val isTargetHighlighted =
            nearbyInteraction != null && nearbyInteraction.tileX == x && nearbyInteraction.tileY == y

          when (tile) {
            AdventureTileType.TREE -> {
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
            AdventureTileType.HOUSE -> {
              drawPokemonHouse(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                tileY = y,
                biome = biome,
                windSway = windSway,
                pulseAlpha = pulseAlpha,
                isNightOrDusk = isNightOrDusk,
                isEntranceHighlighted = isTargetHighlighted,
              )
            }
            AdventureTileType.MART -> {
              drawPokemonMart(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                tileY = y,
                isNightOrDusk = isNightOrDusk,
                pulseAlpha = pulseAlpha,
                isHighlighted = isTargetHighlighted,
              )
            }
            AdventureTileType.SHRINE -> {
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
            AdventureTileType.ROCK_WALL -> {
              drawRoundRect(
                color = Color(0xFF3A4154),
                topLeft = Offset(left + tileW * 0.08f, top + tileH * 0.08f),
                size = Size(tileW * 0.84f, tileH * 0.84f),
                cornerRadius = CornerRadius(6f, 6f),
              )
            }
            AdventureTileType.NPC -> {
              val npc = location.npcs.firstOrNull { it.x == x && it.y == y }
              val isNpcAvailable = npc?.let { npcAvailabilityById[it.id]?.isAvailable != false } ?: true
              if (isNpcAvailable) {
                TrainerSpriteSheet.drawCharacterFrame(
                  drawScope = this,
                  sheet = TrainerSpriteSheet.playerSheet,
                  direction = FacingDirection.DOWN,
                  frameCol = 0,
                  tileLeft = left,
                  tileTop = top,
                  tileWidth = tileW,
                  tileHeight = tileH,
                  bobOffsetY = idleBobPx * 0.5f,
                )
                drawCircle(EmeraldMeadow, 5f, Offset(left + tileW * 0.82f, top + tileH * 0.18f))
              } else {
                // Subtle away marker when scheduled NPC is currently resting or relocated
                drawCircle(
                  color = Color(0xFF94A3B8).copy(alpha = 0.28f),
                  radius = tileW * 0.26f,
                  center = Offset(cx, cy + tileH * 0.08f),
                )
                drawCircle(
                  color = Color(0xFFF59E0B).copy(alpha = 0.72f),
                  radius = tileW * 0.26f,
                  center = Offset(cx, cy + tileH * 0.08f),
                  style = Stroke(width = 2f),
                )
                drawCircle(Color(0xFF94A3B8), 4f, Offset(left + tileW * 0.82f, top + tileH * 0.18f))
              }
            }
            AdventureTileType.BOSS -> {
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
            }
            AdventureTileType.CHEST -> {
              val treasure = location.treasures.firstOrNull { it.x == x && it.y == y }
              val rarity = treasure?.rarity ?: ChestRarity.COMMON
              val opened = treasure != null && treasure.id in progress.collectedTreasureIds
              val isSealed =
                treasure?.requiresPuzzleId != null &&
                  treasure.requiresPuzzleId !in progress.solvedPuzzleIds
              val isAnimatingThisChest =
                openingChest != null && openingChest.tileX == x && openingChest.tileY == y
              val lidProgress =
                when {
                  isAnimatingThisChest -> chestOpenAnim.value
                  opened -> 1f
                  else -> 0f
                }
              drawTreasureChest(
                left = left,
                top = top,
                tileW = tileW,
                tileH = tileH,
                rarity = rarity,
                openProgress = lidProgress,
                openedIdle = opened && !isAnimatingThisChest,
                isSealed = isSealed,
                isHighlighted = isTargetHighlighted && !opened,
                pulseAlpha = pulseAlpha,
                particlePhase = particlePhase,
              )
            }
            AdventureTileType.LOCKED_DOOR -> {
              if (solvedAtTile) {
                drawRoundRect(EmeraldMeadow.copy(alpha = 0.28f), Offset(left + tileW * 0.18f, top + tileH * 0.14f), Size(tileW * 0.64f, tileH * 0.72f), CornerRadius(6f, 6f), style = Stroke(3f))
              } else {
                drawRoundRect(Color(0xFF64748B), Offset(left + tileW * 0.14f, top + tileH * 0.14f), Size(tileW * 0.72f, tileH * 0.72f), CornerRadius(6f, 6f))
                drawCircle(GoldenCompass, tileW * 0.16f, Offset(cx, cy))
              }
            }
            AdventureTileType.SECRET_WALL -> {
              if (!solvedAtTile) {
                drawRoundRect(Color(0xFF334155), Offset(left + tileW * 0.10f, top + tileH * 0.10f), Size(tileW * 0.80f, tileH * 0.80f), CornerRadius(6f, 6f))
                drawLine(GoldenCompass.copy(alpha = 0.65f), Offset(left + tileW * 0.3f, top + tileH * 0.25f), Offset(left + tileW * 0.65f, top + tileH * 0.72f), 3f)
              }
            }
            AdventureTileType.MOVABLE_BOULDER -> {
              if (solvedAtTile) {
                drawCircle(EmeraldMeadow.copy(alpha = 0.45f), tileW * 0.28f, Offset(cx, cy), style = Stroke(3f))
              } else {
                drawCircle(Color(0xFF78716C), tileW * 0.36f, Offset(cx, cy))
                drawCircle(Color(0xFFA8A29E), tileW * 0.20f, Offset(cx - tileW * 0.08f, cy - tileH * 0.08f))
              }
            }
            AdventureTileType.SIGN -> {
              drawRect(Color(0xFF78350F), Offset(left + tileW * 0.44f, top + tileH * 0.58f), Size(tileW * 0.12f, tileH * 0.30f))
              drawRoundRect(Color(0xFFD97706), Offset(left + tileW * 0.20f, top + tileH * 0.22f), Size(tileW * 0.60f, tileH * 0.40f), CornerRadius(4f, 4f))
            }
            else -> Unit
          }

          if (isTargetHighlighted &&
            tile != AdventureTileType.GRASS &&
            tile != AdventureTileType.HOUSE &&
            tile != AdventureTileType.CHEST
          ) {
            drawRoundRect(
              color = GoldenCompass.copy(alpha = pulseAlpha * 0.8f),
              topLeft = Offset(left + 2f, top + 2f),
              size = Size(tileW - 4f, tileH - 4f),
              cornerRadius = CornerRadius(6f, 6f),
              style = Stroke(width = 3f),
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

      // Atmospheric Time-of-Day lighting overlay
      val timeTint =
        when (timeOfDay) {
          TimeOfDay.DAWN -> Color(0xFFF59E0B).copy(alpha = 0.08f)
          TimeOfDay.DAY -> Color.Transparent
          TimeOfDay.DUSK -> Color(0xFF7C3AED).copy(alpha = 0.14f)
          TimeOfDay.NIGHT -> Color(0xFF0F172A).copy(alpha = 0.28f)
        }
      if (timeTint != Color.Transparent) {
        drawRect(color = timeTint, size = size)
      }

      // Weather atmospheric particles (animated smoothly via particlePhase)
      when (progress.currentWeather) {
        WeatherState.RAIN, WeatherState.STORM -> {
          val isStorm = progress.currentWeather == WeatherState.STORM
          val dropColor = Color(0xFF93C5FD).copy(alpha = if (isStorm) 0.48f else 0.34f)
          val count = if (isStorm) 24 else 16
          for (i in 0 until count) {
            val baseX = ((i * 73) % 100) / 100f
            val baseY = ((i * 41) % 100) / 100f
            val rx = ((baseX - particlePhase * (if (isStorm) 0.45f else 0.25f) + 1f) % 1f) * size.width
            val ry = ((baseY + particlePhase * (if (isStorm) 1.35f else 1.0f)) % 1f) * size.height
            drawLine(
              dropColor,
              Offset(rx, ry),
              Offset(rx - (if (isStorm) 11f else 7f), ry + (if (isStorm) 22f else 16f)),
              strokeWidth = if (isStorm) 2.4f else 1.8f,
            )
          }
          if (isStorm && particlePhase in 0.78f..0.82f) {
            drawRect(Color.White.copy(alpha = 0.08f), size = size)
          }
        }
        WeatherState.SUNLIGHT -> {
          drawRect(Color(0xFFFDE68A).copy(alpha = 0.06f * pulseAlpha), size = size)
        }
        WeatherState.MIST -> {
          drawRect(Color(0xFFE2E8F0).copy(alpha = 0.12f * pulseAlpha), size = size)
        }
        WeatherState.ASHFALL -> {
          val ash = Color(0xFFFB923C).copy(alpha = 0.45f)
          for (i in 0..14) {
            val baseX = ((i * 67) % 100) / 100f
            val baseY = ((i * 53) % 100) / 100f
            val ax = ((baseX + particlePhase * 0.18f) % 1f) * size.width
            val ay = ((baseY + particlePhase * 0.65f) % 1f) * size.height
            drawCircle(ash, 3.0f, Offset(ax, ay))
          }
        }
        WeatherState.SNOW -> {
          val snow = Color(0xFFF8FAFC).copy(alpha = 0.72f)
          for (i in 0..19) {
            val baseX = ((i * 59) % 100) / 100f
            val baseY = ((i * 37) % 100) / 100f
            val drift = kotlin.math.sin((particlePhase * 6.28f + i).toDouble()).toFloat() * 0.025f
            val sx = ((baseX + drift + 1f) % 1f) * size.width
            val sy = ((baseY + particlePhase * 0.55f) % 1f) * size.height
            drawCircle(snow, if (i % 3 == 0) 3.6f else 2.4f, Offset(sx, sy))
          }
        }
        WeatherState.CLEAR -> Unit
      }
    }
  }
}

fun adventureTileCanDirectInteract(
  location: AdventureLocation,
  x: Int,
  y: Int,
  progress: ExplorationProgress,
): Boolean {
  if (!AdventureWorldEngine.isWithinBounds(location, x, y)) return false
  val tile = location.grid[y][x]
  if (tile == AdventureTileType.CHEST) {
    val treasure = location.treasures.firstOrNull { it.x == x && it.y == y }
    return treasure == null || treasure.id !in progress.collectedTreasureIds
  }
  return !AdventureWorldEngine.isTilePassable(location, x, y, progress) &&
    tile in
      setOf(
        AdventureTileType.SHRINE,
        AdventureTileType.MART,
        AdventureTileType.HOUSE,
        AdventureTileType.NPC,
        AdventureTileType.BOSS,
        AdventureTileType.SIGN,
        AdventureTileType.CHEST,
        AdventureTileType.SWITCH,
        AdventureTileType.LOCKED_DOOR,
        AdventureTileType.MOVABLE_BOULDER,
        AdventureTileType.SECRET_WALL,
        AdventureTileType.LEGENDARY_ALTAR,
      )
}

fun adventureTileTapDelta(dx: Int, dy: Int): Pair<Int, Int> =
  if (abs(dx) >= abs(dy)) (if (dx > 0) 1 else -1) to 0
  else 0 to (if (dy > 0) 1 else -1)

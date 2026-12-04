package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ShieldMoon
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureQuest
import com.example.domain.model.ExplorationProgress
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.pokemonTypeColor
import kotlin.math.hypot

fun environmentAccentColor(env: AdventureEnvironmentType): Color =
  when (env) {
    AdventureEnvironmentType.FOREST -> Color(0xFF22C55E)
    AdventureEnvironmentType.CAVE -> Color(0xFFA855F7)
    AdventureEnvironmentType.MOUNTAIN -> Color(0xFF38BDF8)
    AdventureEnvironmentType.BEACH -> Color(0xFFF59E0B)
    AdventureEnvironmentType.ISLAND -> Color(0xFF06B6D4)
    AdventureEnvironmentType.ANCIENT_RUINS -> Color(0xFFC084FC)
    AdventureEnvironmentType.ABANDONED_LAB -> Color(0xFF3B82F6)
    AdventureEnvironmentType.UNDERGROUND_TUNNEL -> Color(0xFF94A3B8)
    AdventureEnvironmentType.LEGENDARY_SHRINE -> Color(0xFFEF4444)
    AdventureEnvironmentType.HIDDEN_VILLAGE -> Color(0xFF2EC4B6)
  }

@Composable
fun AdventureWorldMapScreen(
  locations: List<AdventureLocation>,
  progress: ExplorationProgress,
  trainerBadges: Int,
  isLocationUnlocked: (AdventureLocation) -> Boolean,
  onFastTravel: (String) -> Unit,
  onBack: () -> Unit,
) {
  var selectedId by remember(progress.currentLocationId) {
    mutableStateOf(progress.currentLocationId)
  }
  val selectedLocation = locations.firstOrNull { it.id == selectedId } ?: locations.first()
  val isSelectedUnlocked = isLocationUnlocked(selectedLocation)
  val isSelectedDiscovered = selectedLocation.id in progress.discoveredLocationIds
  val isCurrent = selectedLocation.id == progress.currentLocationId

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("world_map_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Explore")
          }
          Column {
            Text("PokéRealm Adventure Atlas", style = MaterialTheme.typography.titleLarge)
            Text(
              "Discovered ${progress.discoveredLocationIds.size}/${locations.size} regions",
              style = MaterialTheme.typography.bodySmall,
              color = EmeraldMeadow,
            )
          }
        }
        Icon(Icons.Filled.Map, contentDescription = null, tint = GoldenCompass)
      }

      // Interactive Connected Node Graph Map
      Card(
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      ) {
        Canvas(
          modifier =
            Modifier.fillMaxWidth()
              .aspectRatio(1.15f)
              .testTag("adventure_world_map_canvas")
              .pointerInput(locations) {
                detectTapGestures { offset ->
                  val hit =
                    locations.minByOrNull { loc ->
                      val cx = loc.mapX * size.width
                      val cy = loc.mapY * size.height
                      hypot(offset.x - cx, offset.y - cy)
                    }
                  if (hit != null) {
                    val dist = hypot(offset.x - hit.mapX * size.width, offset.y - hit.mapY * size.height)
                    if (dist <= size.width * 0.12f) {
                      selectedId = hit.id
                    }
                  }
                }
              }
        ) {
          drawRect(
            brush =
              Brush.linearGradient(
                listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF12263A))
              )
          )

          // Draw subtle coordinate grid lines
          val stepX = size.width / 8f
          val stepY = size.height / 8f
          for (i in 1..7) {
            drawLine(
              color = Color.White.copy(alpha = 0.05f),
              start = Offset(i * stepX, 0f),
              end = Offset(i * stepX, size.height),
              strokeWidth = 1.5f,
            )
            drawLine(
              color = Color.White.copy(alpha = 0.05f),
              start = Offset(0f, i * stepY),
              end = Offset(size.width, i * stepY),
              strokeWidth = 1.5f,
            )
          }

          val byId = locations.associateBy { it.id }
          val drawnEdges = mutableSetOf<Pair<String, String>>()

          // Draw connection roads & secret paths
          locations.forEach { src ->
            src.connectedLocationIds.forEach { dstId ->
              val key =
                if (src.id < dstId) src.id to dstId else dstId to src.id
              if (key !in drawnEdges) {
                drawnEdges.add(key)
                val dst = byId[dstId] ?: return@forEach
                val bothUnlocked = isLocationUnlocked(src) && isLocationUnlocked(dst)
                val isSecretOrDungeon =
                  src.isDungeon || dst.isDungeon || src.environment == AdventureEnvironmentType.HIDDEN_VILLAGE || dst.environment == AdventureEnvironmentType.HIDDEN_VILLAGE
                drawLine(
                  color =
                    when {
                      !bothUnlocked -> Color.White.copy(alpha = 0.18f)
                      isSecretOrDungeon -> GoldenCompass.copy(alpha = 0.65f)
                      else -> EmeraldMeadow.copy(alpha = 0.72f)
                    },
                  start = Offset(src.mapX * size.width, src.mapY * size.height),
                  end = Offset(dst.mapX * size.width, dst.mapY * size.height),
                  strokeWidth = if (bothUnlocked) 5f else 3f,
                  pathEffect =
                    if (!bothUnlocked || isSecretOrDungeon) PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    else null,
                )
              }
            }
          }

          // Draw location nodes
          locations.forEach { loc ->
            val center = Offset(loc.mapX * size.width, loc.mapY * size.height)
            val unlocked = isLocationUnlocked(loc)
            val discovered = loc.id in progress.discoveredLocationIds
            val accent = environmentAccentColor(loc.environment)
            val nodeRadius = if (loc.id == selectedId) 26f else 20f

            if (loc.id == progress.currentLocationId) {
              drawCircle(
                color = GoldenCompass.copy(alpha = 0.32f),
                radius = nodeRadius + 12f,
                center = center,
              )
            }

            if (loc.id == selectedId) {
              drawCircle(
                color = Color.White,
                radius = nodeRadius + 5f,
                center = center,
                style = Stroke(width = 3.5f),
              )
            }

            drawCircle(
              color = if (unlocked) accent else Color(0xFF334155),
              radius = nodeRadius,
              center = center,
            )

            if (discovered) {
              drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = 7f,
                center = center,
              )
            }
          }
        }
      }

      // Quick region chips for accessible touch selection & testing
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        locations.forEach { loc ->
          FilterChip(
            selected = loc.id == selectedLocation.id,
            onClick = { selectedId = loc.id },
            label = { Text(loc.name, style = MaterialTheme.typography.labelMedium) },
            modifier = Modifier.testTag("map_node_${loc.id}"),
          )
        }
      }

      // Selected Region Detail Card
      Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, environmentAccentColor(selectedLocation.environment).copy(alpha = 0.6f)),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(selectedLocation.name, style = MaterialTheme.typography.titleLarge)
              Text(
                selectedLocation.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = environmentAccentColor(selectedLocation.environment).copy(alpha = 0.18f),
            ) {
              Text(
                text =
                  if (selectedLocation.isDungeon) "${selectedLocation.environment.label} (${selectedLocation.stageNumber}/${selectedLocation.totalStages})"
                  else selectedLocation.environment.label,
                style = MaterialTheme.typography.labelSmall,
                color = environmentAccentColor(selectedLocation.environment),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            selectedLocation.preferredTypes.take(4).forEach { typeName ->
              Surface(
                shape = RoundedCornerShape(50),
                color = pokemonTypeColor(typeName).copy(alpha = 0.22f),
              ) {
                Text(
                  text = typeName.replaceFirstChar { it.uppercase() },
                  style = MaterialTheme.typography.labelSmall,
                  color = pokemonTypeColor(typeName),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }

          val statusLine =
            when {
              !isSelectedUnlocked -> "Locked: ${selectedLocation.unlockDescription}"
              isCurrent -> "You are currently exploring this region."
              isSelectedDiscovered -> "Discovered & open for Fast Travel."
              else -> "Unlocked! Ready to explore for the first time."
            }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
              imageVector = if (isSelectedUnlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
              contentDescription = null,
              tint = if (isSelectedUnlocked) EmeraldMeadow else CrimsonOrb,
              modifier = Modifier.size(16.dp),
            )
            Text(statusLine, style = MaterialTheme.typography.bodySmall)
          }

          Button(
            onClick = { onFastTravel(selectedLocation.id) },
            enabled = isSelectedUnlocked && !isCurrent,
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("map_fast_travel_button"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isSelectedUnlocked) SapphireSky else MaterialTheme.colorScheme.surfaceVariant
              ),
          ) {
            Icon(Icons.Filled.FlightTakeoff, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                when {
                  isCurrent -> "Currently Here"
                  isSelectedUnlocked -> "Fast Travel to ${selectedLocation.name}"
                  else -> "Locked Region"
                },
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

private enum class QuestFilterTab(val label: String) {
  ACTIVE("Active & Open"),
  LEGENDARY("Legendary"),
  COMPLETED("Completed"),
}

@Composable
fun AdventureQuestLogScreen(
  quests: List<AdventureQuest>,
  locationsCount: Int,
  progress: ExplorationProgress,
  trainerBadges: Int,
  isObjectiveMet: (AdventureQuest) -> Boolean,
  onClaimQuest: (AdventureQuest) -> Unit,
  onBack: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf(QuestFilterTab.ACTIVE) }

  val filteredQuests =
    remember(quests, progress, selectedTab) {
      when (selectedTab) {
        QuestFilterTab.ACTIVE -> quests.filter { it.id !in progress.completedQuestIds }
        QuestFilterTab.LEGENDARY -> quests.filter { it.isLegendaryMission }
        QuestFilterTab.COMPLETED -> quests.filter { it.id in progress.completedQuestIds }
      }
    }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("quests_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Explore")
          }
          Column {
            Text("Adventure Missions & Atlas", style = MaterialTheme.typography.titleLarge)
            Text(
              "Quests, puzzles, & Legendary Expeditions",
              style = MaterialTheme.typography.bodySmall,
              color = GoldenCompass,
            )
          }
        }
        Icon(Icons.Filled.ShieldMoon, contentDescription = null, tint = GoldenCompass)
      }

      // Exploration Milestones Card
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          AtlasStatPill("Regions", "${progress.discoveredLocationIds.size}/$locationsCount", EmeraldMeadow)
          AtlasStatPill("Puzzles", "${progress.solvedPuzzleIds.size}", SapphireSky)
          AtlasStatPill("Treasures", "${progress.collectedTreasureIds.size}", GoldenCompass)
          AtlasStatPill("Legendaries", "${progress.caughtLegendaryIds.size}/2", CrimsonOrb)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QuestFilterTab.entries.forEach { tab ->
          FilterChip(
            selected = selectedTab == tab,
            onClick = { selectedTab = tab },
            label = { Text(tab.label) },
            modifier = Modifier.testTag("quest_tab_${tab.name.lowercase()}"),
          )
        }
      }

      if (filteredQuests.isEmpty()) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Filled.Explore, contentDescription = null, tint = EmeraldMeadow, modifier = Modifier.size(36.dp))
            Text("No quests in this category yet.", style = MaterialTheme.typography.titleMedium)
          }
        }
      } else {
        filteredQuests.forEach { quest ->
          val completed = quest.id in progress.completedQuestIds
          val active = quest.id in progress.activeQuestIds
          val readyToClaim = !completed && isObjectiveMet(quest)

          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border =
              BorderStroke(
                1.dp,
                when {
                  readyToClaim -> GoldenCompass
                  quest.isLegendaryMission -> CrimsonOrb.copy(alpha = 0.65f)
                  completed -> EmeraldMeadow.copy(alpha = 0.55f)
                  else -> MaterialTheme.colorScheme.outline
                },
              ),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = quest.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                Surface(
                  shape = RoundedCornerShape(50),
                  color =
                    when {
                      completed -> EmeraldMeadow.copy(alpha = 0.2f)
                      readyToClaim -> GoldenCompass.copy(alpha = 0.22f)
                      active -> SapphireSky.copy(alpha = 0.2f)
                      else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                ) {
                  Text(
                    text =
                      when {
                        completed -> "Completed"
                        readyToClaim -> "Ready to Claim"
                        active -> "Active"
                        else -> "Available"
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color =
                      when {
                        completed -> EmeraldMeadow
                        readyToClaim -> GoldenCompass
                        active -> SapphireSky
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                      },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }

              Text(
                text = quest.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldenCompass, modifier = Modifier.size(14.dp))
                  Text(
                    text =
                      "${quest.rewardCoins}c" +
                        (quest.rewardItemId?.let {
                          " + ${quest.rewardItemQty}x ${it.replace("_", " ").replaceFirstChar { c -> c.uppercase() }}"
                        } ?: ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldenCompass,
                  )
                }

                if (readyToClaim) {
                  Button(
                    onClick = { onClaimQuest(quest) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenCompass, contentColor = MidnightBg),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("claim_quest_${quest.id}"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Claim", maxLines = 1, softWrap = false)
                  }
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
private fun AtlasStatPill(label: String, value: String, color: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureLocation
import com.example.domain.model.ExplorationProgress
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor
import com.example.ui.theme.rememberAdaptiveLayoutMetrics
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
  BackHandler(onBack = onBack)

  var selectedId by remember(progress.currentLocationId) {
    mutableStateOf(progress.currentLocationId)
  }
  val selectedLocation = locations.firstOrNull { it.id == selectedId } ?: locations.first()
  val isSelectedUnlocked = isLocationUnlocked(selectedLocation)
  val isSelectedDiscovered = selectedLocation.id in progress.discoveredLocationIds
  val isCurrent = selectedLocation.id == progress.currentLocationId
  val emeraldText = adaptiveAccent(EmeraldMeadow)
  val goldText = adaptiveAccent(GoldenCompass)

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val metrics = rememberAdaptiveLayoutMetrics()

    val mapCard: @Composable (Modifier) -> Unit = { cardModifier ->
      Card(
        modifier = cardModifier,
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      ) {
        BoxWithConstraints(
          modifier =
            if (metrics.isTwoColumnLandscape) {
              Modifier.fillMaxWidth().heightIn(min = 210.dp, max = (metrics.maxHeight - 130.dp).coerceAtLeast(210.dp))
            } else {
              Modifier.fillMaxWidth().aspectRatio(1.15f)
            },
        ) {
          val mapWidth = maxWidth
          val mapHeight = maxHeight
          Canvas(
            modifier =
              Modifier.fillMaxSize()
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

            locations.forEach { src ->
              src.connectedLocationIds.forEach { dstId ->
                val key = if (src.id < dstId) src.id to dstId else dstId to src.id
                if (key !in drawnEdges) {
                  drawnEdges.add(key)
                  val dst = byId[dstId] ?: return@forEach
                  val bothUnlocked = isLocationUnlocked(src) && isLocationUnlocked(dst)
                  val isSecretOrDungeon =
                    src.isDungeon || dst.isDungeon ||
                      src.environment == AdventureEnvironmentType.HIDDEN_VILLAGE ||
                      dst.environment == AdventureEnvironmentType.HIDDEN_VILLAGE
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

          locations.forEach { loc ->
            val unlocked = isLocationUnlocked(loc)
            val discovered = loc.id in progress.discoveredLocationIds
            val stateDesc =
              when {
                loc.id == progress.currentLocationId -> "current location"
                !unlocked -> "locked"
                discovered -> "discovered"
                else -> "unlocked"
              }
            val hitSize = 48.dp
            val xOff = (mapWidth * loc.mapX - hitSize / 2).coerceIn(0.dp, (mapWidth - hitSize).coerceAtLeast(0.dp))
            val yOff = (mapHeight * loc.mapY - hitSize / 2).coerceIn(0.dp, (mapHeight - hitSize).coerceAtLeast(0.dp))
            Box(
              modifier =
                Modifier.offset(x = xOff, y = yOff)
                  .size(hitSize)
                  .clip(CircleShape)
                  .clickable { selectedId = loc.id }
                  .testTag("map_canvas_node_${loc.id}")
                  .semantics { contentDescription = "${loc.name}, $stateDesc" }
            )
          }
        }
      }
    }

    val chipsStrip: @Composable () -> Unit = {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        locations.forEach { loc ->
          FilterChip(
            selected = loc.id == selectedLocation.id,
            onClick = { selectedId = loc.id },
            label = { Text(loc.name, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("map_node_${loc.id}"),
          )
        }
      }
    }

    val regionDetailCard: @Composable () -> Unit = {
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
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(selectedLocation.name, style = MaterialTheme.typography.titleLarge)
              Text(
                selectedLocation.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            val envAccent = environmentAccentColor(selectedLocation.environment)
            val envTextColor = adaptiveAccent(envAccent)
            Surface(
              shape = RoundedCornerShape(50),
              color = envAccent.copy(alpha = 0.18f),
            ) {
              Text(
                text =
                  if (selectedLocation.isDungeon) "${selectedLocation.environment.label} (${selectedLocation.stageNumber}/${selectedLocation.totalStages})"
                  else selectedLocation.environment.label,
                style = MaterialTheme.typography.labelSmall,
                color = envTextColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            selectedLocation.preferredTypes.take(4).forEach { typeName ->
              val tColor = pokemonTypeColor(typeName)
              val tTextColor = adaptiveAccent(tColor)
              Surface(
                shape = RoundedCornerShape(50),
                color = tColor.copy(alpha = 0.22f),
              ) {
                Text(
                  text = typeName.replaceFirstChar { it.uppercase() },
                  style = MaterialTheme.typography.labelSmall,
                  color = tTextColor,
                  fontWeight = FontWeight.SemiBold,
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

    val headerRow: @Composable () -> Unit = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("world_map_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Explore")
          }
          Column {
            Text(stringResource(R.string.map_title), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
              "Discovered ${progress.discoveredLocationIds.size}/${locations.size} regions",
              style = MaterialTheme.typography.bodySmall,
              color = emeraldText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Icon(Icons.Filled.Map, contentDescription = null, tint = goldText)
      }
    }

    if (metrics.isTwoColumnLandscape) {
      Column(
        modifier = Modifier.widthIn(max = 1040.dp).fillMaxSize().padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        headerRow()
        Row(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Column(
            modifier = Modifier.weight(1.08f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            mapCard(Modifier.fillMaxWidth().weight(1f, fill = false))
            chipsStrip()
          }
          Column(
            modifier = Modifier.weight(0.92f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            regionDetailCard()
          }
        }
      }
    } else {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          headerRow()
          mapCard(Modifier.fillMaxWidth())
          chipsStrip()
          regionDetailCard()
        }
      }
    }
  }
}

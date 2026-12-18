package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AdventureQuest
import com.example.domain.model.ExplorationProgress
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent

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
  BackHandler(onBack = onBack)

  var selectedTab by remember { mutableStateOf(QuestFilterTab.ACTIVE) }
  val goldText = adaptiveAccent(GoldenCompass)
  val emeraldText = adaptiveAccent(EmeraldMeadow)
  val sapphireText = adaptiveAccent(SapphireSky)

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
        Row(
          modifier = Modifier.weight(1f).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("quests_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Explore")
          }
          Column {
            Text(
              text = stringResource(R.string.quests_title),
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.quests_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = goldText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Icon(Icons.Filled.ShieldMoon, contentDescription = null, tint = goldText)
      }

      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalArrangement = Arrangement.spacedBy(8.dp),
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
            label = { Text(tab.label, maxLines = 1) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("quest_tab_${tab.name.lowercase()}"),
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
            Text(stringResource(R.string.quests_empty), style = MaterialTheme.typography.titleMedium)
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
                        completed -> emeraldText
                        readyToClaim -> goldText
                        active -> sapphireText
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                      },
                    fontWeight = FontWeight.SemiBold,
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
                Row(
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = goldText, modifier = Modifier.size(14.dp))
                  Text(
                    text =
                      "${quest.rewardCoins}c" +
                        (quest.rewardItemId?.let {
                          " + ${quest.rewardItemQty}x ${it.replace("_", " ").replaceFirstChar { c -> c.uppercase() }}"
                        } ?: ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = goldText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                if (readyToClaim) {
                  Button(
                    onClick = { onClaimQuest(quest) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenCompass, contentColor = MidnightBg),
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("claim_quest_${quest.id}"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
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
    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = adaptiveAccent(color))
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

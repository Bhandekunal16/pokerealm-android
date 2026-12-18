package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AdventureLocation
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.TimeOfDay
import com.example.domain.world.GameClockState
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.FloatingHudColors
import com.example.ui.components.HpProgressBar
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.OverworldGlassSurface
import com.example.ui.theme.SapphireSky

@Composable
internal fun CompactAdventureTopBar(
  location: AdventureLocation,
  envAccent: Color,
  totalLocationsCount: Int,
  progress: ExplorationProgress,
  timeOfDay: TimeOfDay,
  clockState: GameClockState,
  leadPokemon: OwnedPokemon?,
  coins: Int,
  isOnline: Boolean,
  isSyncing: Boolean,
  onRefreshClock: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = OverworldGlassSurface.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, envAccent.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = location.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (location.isDungeon) {
            HudStatusBadge(
              label = "F${location.stageNumber}/${location.totalStages}",
              tint = envAccent,
            )
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ClockChip(
            timeOfDay = timeOfDay,
            formattedClockLabel = clockState.formattedClockLabel,
            onClick = onRefreshClock,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = GoldenCompass.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                Icons.Filled.MonetizationOn,
                contentDescription = "PokéCoins",
                tint = GoldenCompass,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "$coins",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = GoldenCompass,
              )
            }
          }
          ConnectivityBadge(isOnline = isOnline, isSyncing = isSyncing, onDarkContainer = true)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (leadPokemon != null) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "${leadPokemon.displayName} Lv.${leadPokemon.level}",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = Color.White.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            HpProgressBar(
              currentHp = leadPokemon.currentHp,
              maxHp = leadPokemon.maxHp,
              height = 6.dp,
              showLabel = false,
              modifier = Modifier.weight(1f),
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          HudStatusBadge(label = progress.currentWeather.label, tint = SapphireSky)
          HudStatusBadge(
            label = "${progress.discoveredLocationIds.size}/$totalLocationsCount",
            tint = EmeraldMeadow,
          )
          if (progress.collectedKeys.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(50), color = CrimsonOrb.copy(alpha = 0.22f)) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = CrimsonOrb, modifier = Modifier.size(10.dp))
                Text(
                  text = "${progress.collectedKeys.size}",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = CrimsonOrb,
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
internal fun ClockChip(
  timeOfDay: TimeOfDay,
  formattedClockLabel: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = OverworldGlassSurface.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.55f)),
    modifier =
      Modifier.clip(RoundedCornerShape(50))
        .clickable(onClick = onClick)
        .testTag("time_of_day_chip"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector =
          if (timeOfDay == TimeOfDay.NIGHT || timeOfDay == TimeOfDay.DUSK) Icons.Filled.Brightness4
          else Icons.Filled.WbSunny,
        contentDescription = null,
        tint = GoldenCompass,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = formattedClockLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        fontWeight = FontWeight.SemiBold,
        color = GoldenCompass,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
internal fun HudStatusBadge(label: String, tint: Color) {
  Surface(
    shape = RoundedCornerShape(50),
    color = tint.copy(alpha = 0.16f),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = tint,
      maxLines = 1,
      softWrap = false,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

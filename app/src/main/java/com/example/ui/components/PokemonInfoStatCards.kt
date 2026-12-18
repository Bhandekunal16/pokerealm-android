package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.PokemonMove
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpGreen
import com.example.ui.theme.HpRed
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor

@Composable
internal fun InfoHighlightPill(
  icon: ImageVector,
  label: String,
  accent: Color,
) {
  val inkAccent = adaptiveAccent(accent)
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = accent.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = inkAccent,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = inkAccent,
      )
    }
  }
}

@Composable
internal fun StatMeterRow(
  icon: ImageVector,
  label: String,
  value: Int,
  color: Color,
) {
  val fraction = (value.toFloat() / 140f).coerceIn(0.08f, 1f)
  val inkColor = adaptiveAccent(color)
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = inkColor,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(64.dp),
    )
    Box(
      modifier =
        Modifier.weight(1f)
          .height(9.dp)
          .clip(RoundedCornerShape(50))
          .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
      Box(
        modifier =
          Modifier.fillMaxHeight()
            .fillMaxWidth(fraction)
            .clip(RoundedCornerShape(50))
            .background(color)
      )
    }
    Text(
      text = value.toString(),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = inkColor,
      modifier = Modifier.width(34.dp),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoveInfoCard(move: PokemonMove) {
  val moveColor = pokemonTypeColor(move.type)
  val ppFraction = if (move.maxPp <= 0) 0f else move.currentPp.toFloat() / move.maxPp.toFloat()
  val ppColor =
    when {
      ppFraction > 0.5f -> HpGreen
      ppFraction > 0.25f -> HpAmber
      else -> HpRed
    }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = moveColor.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, moveColor.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = move.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        TypeBadge(move.type)
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        MoveMetricChip(text = move.category, tint = moveColor)
        MoveMetricChip(
          text = if (move.power > 0) "PWR ${move.power}" else "Status",
          tint = CrimsonOrb,
        )
        MoveMetricChip(text = "ACC ${move.accuracy}%", tint = SapphireSky)
        MoveMetricChip(text = "PP ${move.currentPp}/${move.maxPp}", tint = ppColor)
      }

      if (move.description.isNotBlank()) {
        Text(
          text = move.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
internal fun MoveMetricChip(text: String, tint: Color) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = tint.copy(alpha = 0.16f),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = adaptiveAccent(tint),
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.battle.StatusCondition
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.HpProgressBar
import com.example.ui.components.TypeBadge
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpRed
import com.example.ui.theme.PoisonPurple
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent

@Composable
internal fun ClassicRpgStatusPlate(
  name: String,
  level: Int,
  primaryType: String,
  secondaryType: String?,
  status: StatusCondition,
  attackStage: Int,
  currentHp: Int,
  maxHp: Int,
  showNumericHp: Boolean,
  accentColor: Color,
  arrowPointsRight: Boolean,
  expFraction: State<Float>? = null,
  partyRoster: List<OwnedPokemon> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val bracketArrowPath = remember { Path() }
  Surface(
    modifier =
      modifier.drawBehind {
        val strokeW = 3.dp.toPx()
        val y = size.height + 2.dp.toPx()
        drawLine(
          color = accentColor.copy(alpha = 0.85f),
          start = Offset(6.dp.toPx(), y),
          end = Offset(size.width - 6.dp.toPx(), y),
          strokeWidth = strokeW,
          cap = StrokeCap.Round,
        )
        val tipX = if (arrowPointsRight) size.width - 2.dp.toPx() else 2.dp.toPx()
        val baseX = if (arrowPointsRight) size.width - 12.dp.toPx() else 12.dp.toPx()
        bracketArrowPath.rewind()
        bracketArrowPath.apply {
          moveTo(tipX, y)
          lineTo(baseX, y - 4.dp.toPx())
          lineTo(baseX, y + 4.dp.toPx())
          close()
        }
        drawPath(bracketArrowPath, color = accentColor.copy(alpha = 0.9f))
      },
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
    shadowElevation = 4.dp,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = ":L$level",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.ExtraBold,
          color = adaptiveAccent(accentColor),
        )
      }
      Spacer(modifier = Modifier.height(3.dp))
      @OptIn(ExperimentalLayoutApi::class)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        TypeBadge(primaryType)
        secondaryType?.let { TypeBadge(it) }
        if (status != StatusCondition.NONE) {
          StatusConditionBadge(status)
        }
        if (attackStage != 0) {
          val sign = if (attackStage > 0) "+" else ""
          val stageColor = if (attackStage > 0) EmeraldMeadow else HpAmber
          Text(
            text = "ATK $sign$attackStage",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = adaptiveAccent(stageColor),
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      HpProgressBar(currentHp = currentHp.coerceAtLeast(0), maxHp = maxHp.coerceAtLeast(1))
      if (showNumericHp) {
        Spacer(modifier = Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (partyRoster.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              partyRoster.forEach { member ->
                Box(
                  modifier =
                    Modifier.size(7.dp)
                      .clip(CircleShape)
                      .background(if (member.isFainted) Color.Gray.copy(alpha = 0.4f) else EmeraldMeadow)
                )
              }
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }
          Text(
            text = "${currentHp.coerceAtLeast(0)} / ${maxHp.coerceAtLeast(1)}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
      if (expFraction != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "EXP",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = adaptiveAccent(ExpCyan),
          )
          val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
          Canvas(modifier = Modifier.weight(1f).height(5.dp)) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, cornerRadius = radius)
            val fraction = expFraction.value.coerceIn(0f, 1f)
            if (fraction > 0f) {
              drawRoundRect(
                color = ExpCyan,
                size = Size(width = size.width * fraction, height = size.height),
                cornerRadius = radius,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun StatusConditionBadge(status: StatusCondition) {
  val tint =
    when (status) {
      StatusCondition.BURN -> HpRed
      StatusCondition.POISON -> PoisonPurple
      StatusCondition.PARALYSIS -> HpAmber
      StatusCondition.SLEEP -> SapphireSky
      StatusCondition.FREEZE -> ExpCyan
      StatusCondition.NONE -> Color.Transparent
    }
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = tint.copy(alpha = 0.22f),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.7f)),
  ) {
    Text(
      text = status.shortCode,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = adaptiveAccent(tint),
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

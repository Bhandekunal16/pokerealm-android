package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpGreen
import com.example.ui.theme.MidnightBg

@Composable
internal fun HealingSanctuaryHeader(
  title: String,
  subtitle: String,
  testTagPrefix: String,
  isDarkSurface: Boolean,
  isCompactHeader: Boolean,
  hpTextColor: Color,
  emeraldTextColor: Color,
  onDismiss: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors =
              listOf(
                EmeraldMeadow.copy(alpha = if (isDarkSurface) 0.36f else 0.28f),
                ExpCyan.copy(alpha = if (isDarkSurface) 0.24f else 0.20f),
                HpGreen.copy(alpha = if (isDarkSurface) 0.16f else 0.14f),
                MaterialTheme.colorScheme.surface,
              )
          )
        )
        .padding(
          start = if (isCompactHeader) 14.dp else 16.dp,
          end = 8.dp,
          top = if (isCompactHeader) 10.dp else 12.dp,
          bottom = if (isCompactHeader) 10.dp else 16.dp,
        ),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val center = Offset(size.width * 0.5f, size.height * 0.56f)
      drawCircle(
        color = EmeraldMeadow.copy(alpha = 0.12f),
        radius = size.minDimension * 0.44f,
        center = center,
        style = Stroke(width = 5f),
      )
      drawCircle(
        color = ExpCyan.copy(alpha = 0.10f),
        radius = size.minDimension * 0.62f,
        center = center,
        style = Stroke(width = 3f),
      )
      drawSparkleStar(
        center = Offset(size.width * 0.16f, size.height * 0.42f),
        radius = 9f,
        color = GoldenCompass.copy(alpha = 0.55f),
      )
      drawSparkleStar(
        center = Offset(size.width * 0.84f, size.height * 0.46f),
        radius = 10f,
        color = ExpCyan.copy(alpha = 0.55f),
      )
    }

    if (isCompactHeader) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.8.dp, EmeraldMeadow.copy(alpha = 0.85f)),
          shadowElevation = 4.dp,
          modifier = Modifier.size(46.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      HpGreen.copy(alpha = 0.24f),
                      EmeraldMeadow.copy(alpha = 0.24f),
                      ExpCyan.copy(alpha = 0.22f),
                    )
                )
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.Favorite,
              contentDescription = null,
              tint = EmeraldMeadow,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = HpGreen.copy(alpha = if (isDarkSurface) 0.22f else 0.16f),
            border = BorderStroke(1.dp, HpGreen.copy(alpha = 0.65f)),
          ) {
            Text(
              text = "PARTY RESTORED",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = hpTextColor,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = emeraldTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onDismiss,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("${testTagPrefix}_close_icon"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close $title dialog",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = HpGreen.copy(alpha = if (isDarkSurface) 0.22f else 0.16f),
            border = BorderStroke(1.dp, HpGreen.copy(alpha = 0.65f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = hpTextColor,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "PARTY RESTORED",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = hpTextColor,
                maxLines = 1,
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_close_icon"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close $title dialog",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(82.dp)) {
          Box(
            modifier =
              Modifier.size(82.dp)
                .background(
                  Brush.radialGradient(
                    colors =
                      listOf(
                        EmeraldMeadow.copy(alpha = 0.42f),
                        HpGreen.copy(alpha = 0.22f),
                        Color.Transparent,
                      )
                  ),
                  shape = CircleShape,
                )
          )
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, EmeraldMeadow.copy(alpha = 0.85f)),
            shadowElevation = 6.dp,
            modifier = Modifier.size(62.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        HpGreen.copy(alpha = 0.24f),
                        EmeraldMeadow.copy(alpha = 0.24f),
                        ExpCyan.copy(alpha = 0.22f),
                      )
                  )
                ),
            ) {
              Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = EmeraldMeadow,
                modifier = Modifier.size(28.dp),
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = GoldenCompass,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(24.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MidnightBg,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(end = 8.dp),
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = emeraldTextColor,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(end = 8.dp),
        )
      }
    }
  }
}

@Composable
internal fun RestorationStatTile(
  icon: ImageVector,
  label: String,
  value: String,
  accentColor: Color,
  textColor: Color,
  isDarkSurface: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = accentColor.copy(alpha = if (isDarkSurface) 0.14f else 0.12f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = accentColor.copy(alpha = if (isDarkSurface) 0.24f else 0.22f),
        modifier = Modifier.size(28.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

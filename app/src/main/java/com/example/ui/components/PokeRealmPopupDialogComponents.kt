package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun PopupDialogHeader(
  title: String,
  badgeText: String,
  icon: ImageVector,
  accentColor: Color,
  secondaryAccent: Color,
  subtitle: String?,
  testTagPrefix: String,
  dismissible: Boolean,
  isDarkSurface: Boolean,
  isCompactHeader: Boolean,
  readableAccent: Color,
  readableSecondary: Color,
  onDismiss: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors =
              listOf(
                accentColor.copy(alpha = if (isDarkSurface) 0.34f else 0.26f),
                secondaryAccent.copy(alpha = if (isDarkSurface) 0.22f else 0.18f),
                MaterialTheme.colorScheme.surface,
              )
          )
        )
        .padding(
          start = if (isCompactHeader) 14.dp else 16.dp,
          end = 8.dp,
          top = if (isCompactHeader) 10.dp else 12.dp,
          bottom = if (isCompactHeader) 10.dp else 14.dp,
        ),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val center = Offset(size.width * 0.5f, size.height * 0.55f)
      drawCircle(
        color = accentColor.copy(alpha = 0.12f),
        radius = size.minDimension * 0.42f,
        center = center,
        style = Stroke(width = 4f),
      )
      drawCircle(
        color = secondaryAccent.copy(alpha = 0.09f),
        radius = size.minDimension * 0.60f,
        center = center,
        style = Stroke(width = 2.5f),
      )
      drawPopupSparkle(Offset(size.width * 0.16f, size.height * 0.44f), 8f, accentColor.copy(alpha = 0.50f))
      drawPopupSparkle(Offset(size.width * 0.84f, size.height * 0.48f), 9f, secondaryAccent.copy(alpha = 0.50f))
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
          border = BorderStroke(1.8.dp, accentColor.copy(alpha = 0.85f)),
          shadowElevation = 4.dp,
          modifier = Modifier.size(44.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      accentColor.copy(alpha = 0.24f),
                      secondaryAccent.copy(alpha = 0.20f),
                    )
                )
              ),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = readableAccent,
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
            color = accentColor.copy(alpha = if (isDarkSurface) 0.22f else 0.16f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.62f)),
          ) {
            Text(
              text = badgeText.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = readableAccent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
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
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = readableSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (dismissible) {
          IconButton(
            onClick = onDismiss,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_close_icon"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close $title",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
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
            color = accentColor.copy(alpha = if (isDarkSurface) 0.22f else 0.16f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.62f)),
          ) {
            Text(
              text = badgeText.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = readableAccent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }

          if (dismissible) {
            IconButton(
              onClick = onDismiss,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("${testTagPrefix}_close_icon"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close $title",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
          } else {
            Spacer(modifier = Modifier.height(48.dp))
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp)) {
          Box(
            modifier =
              Modifier.size(68.dp)
                .background(
                  Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.36f), Color.Transparent)
                  ),
                  shape = CircleShape,
                )
          )
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, accentColor.copy(alpha = 0.85f)),
            shadowElevation = 5.dp,
            modifier = Modifier.size(54.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        accentColor.copy(alpha = 0.24f),
                        secondaryAccent.copy(alpha = 0.20f),
                      )
                  )
                ),
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = readableAccent,
                modifier = Modifier.size(26.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(end = 8.dp),
        )

        if (!subtitle.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = readableSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(end = 8.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun PopupSecondaryButton(
  label: String,
  accentColor: Color,
  testTag: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
internal fun PopupPrimaryButton(
  label: String,
  enabled: Boolean,
  containerColor: Color,
  contentColor: Color,
  testTag: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = containerColor,
        contentColor = contentColor,
      ),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.ExtraBold,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

private fun DrawScope.drawPopupSparkle(
  center: Offset,
  radius: Float,
  color: Color,
) {
  val inner = radius * 0.34f
  val path =
    Path().apply {
      moveTo(center.x, center.y - radius)
      lineTo(center.x + inner, center.y - inner)
      lineTo(center.x + radius, center.y)
      lineTo(center.x + inner, center.y + inner)
      lineTo(center.x, center.y + radius)
      lineTo(center.x - inner, center.y + inner)
      lineTo(center.x - radius, center.y)
      lineTo(center.x - inner, center.y - inner)
      close()
    }
  drawPath(path = path, color = color)
}

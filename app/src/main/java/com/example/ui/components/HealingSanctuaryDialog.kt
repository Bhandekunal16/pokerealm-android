package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpGreen
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.rememberAdaptiveLayoutMetrics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealingSanctuaryDialog(
  title: String,
  subtitle: String,
  message: String,
  confirmLabel: String,
  testTagPrefix: String,
  onDismiss: () -> Unit,
) {
  val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  val emeraldTextColor = if (isDarkSurface) EmeraldMeadow else lerp(EmeraldMeadow, MidnightBg, 0.45f)
  val hpTextColor = if (isDarkSurface) HpGreen else lerp(HpGreen, MidnightBg, 0.45f)
  val cyanTextColor = if (isDarkSurface) ExpCyan else lerp(ExpCyan, MidnightBg, 0.48f)
  val goldTextColor = if (isDarkSurface) GoldenCompass else lerp(GoldenCompass, MidnightBg, 0.50f)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      val metrics = rememberAdaptiveLayoutMetrics()
      val isCompactHeader = metrics.useCompactDialogHeader
      val bodyHorizontalPad = if (metrics.isNarrowPhone) 14.dp else 18.dp

      Card(
        shape = RoundedCornerShape(if (metrics.isNarrowPhone) 20.dp else 26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, EmeraldMeadow.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = metrics.dialogHorizontalPadding)
            .widthIn(max = metrics.dialogMaxWidth)
            .heightIn(max = metrics.dialogMaxHeight)
            .testTag("${testTagPrefix}_dialog"),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          HealingSanctuaryHeader(
            title = title,
            subtitle = subtitle,
            testTagPrefix = testTagPrefix,
            isDarkSurface = isDarkSurface,
            isCompactHeader = isCompactHeader,
            hpTextColor = hpTextColor,
            emeraldTextColor = emeraldTextColor,
            onDismiss = onDismiss,
          )

          Column(
            modifier =
              Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = bodyHorizontalPad, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
              border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.30f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              )
            }

            val fontScale = LocalDensity.current.fontScale
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
              val useSingleRow = maxWidth >= 270.dp && fontScale <= 1.25f
              if (useSingleRow) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  RestorationStatTile(Icons.Filled.Favorite, "Full HP", "100%", HpGreen, hpTextColor, isDarkSurface, Modifier.weight(1f))
                  RestorationStatTile(Icons.Filled.Bolt, "Move PP", "Refilled", ExpCyan, cyanTextColor, isDarkSurface, Modifier.weight(1f))
                  RestorationStatTile(Icons.Filled.AutoAwesome, "Vitality", "Ready", GoldenCompass, goldTextColor, isDarkSurface, Modifier.weight(1f))
                }
              } else {
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                  maxItemsInEachRow = 2,
                ) {
                  RestorationStatTile(Icons.Filled.Favorite, "Full HP", "100%", HpGreen, hpTextColor, isDarkSurface, Modifier.weight(1f))
                  RestorationStatTile(Icons.Filled.Bolt, "Move PP", "Refilled", ExpCyan, cyanTextColor, isDarkSurface, Modifier.weight(1f))
                  RestorationStatTile(Icons.Filled.AutoAwesome, "Vitality", "Ready", GoldenCompass, goldTextColor, isDarkSurface, Modifier.fillMaxWidth())
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .padding(
                  horizontal = bodyHorizontalPad,
                  vertical = if (isCompactHeader) 10.dp else 14.dp,
                ),
          ) {
            Button(
              onClick = onDismiss,
              shape = RoundedCornerShape(16.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = EmeraldMeadow,
                  contentColor = MidnightBg,
                ),
              contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("${testTagPrefix}_confirm_button"),
            ) {
              Icon(imageVector = Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = confirmLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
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

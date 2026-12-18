package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpGreen
import com.example.ui.theme.HpRed
import com.example.ui.theme.OverworldGlassSurface
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.adaptiveAccentOn
import com.example.ui.theme.pokemonTypeColor

@Composable
fun TypeBadge(type: String, modifier: Modifier = Modifier) {
  val bgColor = pokemonTypeColor(type)
  val fgColor = adaptiveAccent(bgColor)
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bgColor.copy(alpha = 0.20f),
    border = androidx.compose.foundation.BorderStroke(1.dp, bgColor.copy(alpha = 0.65f)),
  ) {
    Text(
      text = type.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      color = fgColor,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun HpProgressBar(
  currentHp: Int,
  maxHp: Int,
  modifier: Modifier = Modifier,
  height: Dp = 10.dp,
  showLabel: Boolean = true,
) {
  val fraction = if (maxHp <= 0) 0f else (currentHp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)
  val animatedFraction by animateFloatAsState(
    targetValue = fraction,
    animationSpec = tween(durationMillis = 360),
    label = "hp_anim",
  )
  val targetColor =
    when {
      fraction > 0.5f -> HpGreen
      fraction > 0.22f -> HpAmber
      else -> HpRed
    }
  val barColor by animateColorAsState(targetValue = targetColor, label = "hp_color")

  Column(modifier = modifier) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(height)
          .clip(RoundedCornerShape(50))
          .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Box(
        modifier =
          Modifier.fillMaxHeight()
            .fillMaxWidth(animatedFraction)
            .clip(RoundedCornerShape(50))
            .background(barColor)
      )
    }
    if (showLabel) {
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = "HP $currentHp / $maxHp",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun PokemonArtwork(
  imageUrl: String,
  name: String,
  primaryType: String,
  modifier: Modifier = Modifier,
  size: Dp = 96.dp,
) {
  val typeColor = pokemonTypeColor(primaryType)
  val context = LocalContext.current
  val targetSizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }
  val imageRequest = remember(context, imageUrl, targetSizePx) {
    if (imageUrl.isBlank()) null
    else {
      ImageRequest.Builder(context)
        .data(imageUrl)
        .size(targetSizePx)
        .crossfade(true)
        .build()
    }
  }
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Box(
      modifier =
        Modifier.size(size * 0.85f)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors = listOf(typeColor.copy(alpha = 0.28f), Color.Transparent)
            )
          )
    )
    if (imageRequest == null) {
      OfflinePokemonEmblem(
        name = name,
        primaryType = primaryType,
        modifier = Modifier.fillMaxSize().padding(4.dp),
      )
    } else {
      SubcomposeAsyncImage(
        model = imageRequest,
        contentDescription = "$name artwork",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize().padding(4.dp),
        loading = {
          OfflinePokemonEmblem(name = name, primaryType = primaryType, modifier = Modifier.fillMaxSize())
        },
        error = {
          OfflinePokemonEmblem(name = name, primaryType = primaryType, modifier = Modifier.fillMaxSize())
        },
      )
    }
  }
}

/** Crisp Canvas emblem rendered when offline & artwork is not yet cached on disk. */
@Composable
fun OfflinePokemonEmblem(
  name: String,
  primaryType: String,
  modifier: Modifier = Modifier,
) {
  val accent = pokemonTypeColor(primaryType)
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
      val radius = size.minDimension / 2f
      val center = Offset(size.width / 2f, size.height / 2f)
      drawCircle(
        brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.4f), accent.copy(alpha = 0.12f))),
        radius = radius,
        center = center,
      )
      drawCircle(
        color = accent,
        radius = radius * 0.92f,
        center = center,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f, cap = StrokeCap.Round),
      )
      drawLine(
        color = accent.copy(alpha = 0.5f),
        start = Offset(center.x - radius * 0.85f, center.y),
        end = Offset(center.x + radius * 0.85f, center.y),
        strokeWidth = 3f,
      )
      drawCircle(color = accent, radius = radius * 0.34f, center = center)
    }
    Text(
      text = name.take(2).uppercase(),
      style = MaterialTheme.typography.labelLarge,
      color = Color.White,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
fun ConnectivityBadge(
  isOnline: Boolean,
  isSyncing: Boolean,
  modifier: Modifier = Modifier,
  onDarkContainer: Boolean = false,
) {
  val hostSurface = if (onDarkContainer) OverworldGlassSurface else MaterialTheme.colorScheme.surface
  val rawAccent =
    when {
      isSyncing -> GoldenCompass
      isOnline -> EmeraldMeadow
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val bg =
    when {
      isSyncing -> GoldenCompass.copy(alpha = 0.18f)
      isOnline -> EmeraldMeadow.copy(alpha = 0.18f)
      onDarkContainer -> Color.White.copy(alpha = 0.14f)
      else -> MaterialTheme.colorScheme.surfaceVariant
    }
  val fg =
    when {
      isSyncing || isOnline -> adaptiveAccentOn(hostSurface, rawAccent)
      onDarkContainer -> Color.White.copy(alpha = 0.85f)
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val icon =
    when {
      isSyncing -> Icons.Filled.Sync
      isOnline -> Icons.Filled.CloudDone
      else -> Icons.Filled.CloudOff
    }
  val text =
    when {
      isSyncing -> "Syncing"
      isOnline -> "Online"
      else -> "Offline"
    }

  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(50))
        .background(bg)
        .border(1.dp, fg.copy(alpha = 0.5f), RoundedCornerShape(50))
        .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(imageVector = icon, contentDescription = text, tint = fg, modifier = Modifier.size(14.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

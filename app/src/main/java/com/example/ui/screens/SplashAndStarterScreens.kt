package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.TrainerProfile
import com.example.ui.components.ConnectivityBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.rememberAdaptiveLayoutMetrics

@Composable
fun SplashScreen(
  hasSavedGame: Boolean,
  trainerProfile: TrainerProfile?,
  isOnline: Boolean,
  isSyncing: Boolean,
  onContinue: () -> Unit,
  onStartNew: () -> Unit,
) {
  val pulseTransition = rememberInfiniteTransition(label = "orb_pulse")
  val orbScale by pulseTransition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "orb_scale",
  )

  Box(modifier = Modifier.fillMaxSize().background(MidnightBg)) {
    Image(
      painter = painterResource(id = R.drawable.img_hero_adventure),
      contentDescription = "PokéRealm landscape illustration",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  MidnightBg.copy(alpha = 0.55f),
                  MidnightBg.copy(alpha = 0.72f),
                  MidnightBg.copy(alpha = 0.96f),
                )
            )
          )
    )

    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      val metrics = rememberAdaptiveLayoutMetrics()
      val isCompactPortrait = !metrics.isLandscape && (metrics.isNarrowPhone || metrics.maxHeight < 640.dp)

      if (metrics.isTwoColumnLandscape) {
        val compactLandscape = metrics.maxHeight < 460.dp
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier =
              Modifier.widthIn(max = 980.dp)
                .fillMaxSize()
                .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
              ) {
                Text(
                  text = "ANDROID RPG EDITION",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldenCompass,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
              }
              Spacer(modifier = Modifier.height(if (compactLandscape) 10.dp else 16.dp))
              SplashEmblemOrb(
                orbScale = orbScale,
                size = if (compactLandscape) 74.dp else 96.dp,
              )
              Spacer(modifier = Modifier.height(if (compactLandscape) 10.dp else 14.dp))
              Text(
                text = stringResource(R.string.app_name),
                style =
                  if (compactLandscape) MaterialTheme.typography.headlineLarge
                  else MaterialTheme.typography.displayMedium,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.splash_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
              )
            }

            Column(
              modifier =
                Modifier.weight(1.05f)
                  .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 10.dp else 12.dp),
              horizontalAlignment = Alignment.End,
            ) {
              ConnectivityBadge(isOnline = isOnline, isSyncing = isSyncing)
              SplashActionSection(
                hasSavedGame = hasSavedGame,
                trainerProfile = trainerProfile,
                compact = compactLandscape,
                onContinue = onContinue,
                onStartNew = onStartNew,
              )
            }
          }
        }
      } else {
        val safeHeight = maxHeight
        Column(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Column(
            modifier =
              Modifier.widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(min = safeHeight)
                .padding(
                  horizontal = metrics.horizontalPadding,
                  vertical = if (isCompactPortrait) 16.dp else 24.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
              ) {
                Text(
                  text = "ANDROID RPG EDITION",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldenCompass,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
              ConnectivityBadge(isOnline = isOnline, isSyncing = isSyncing)
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(vertical = if (isCompactPortrait) 10.dp else 16.dp),
            ) {
              SplashEmblemOrb(
                orbScale = orbScale,
                size = if (isCompactPortrait) 76.dp else 104.dp,
              )
              Spacer(modifier = Modifier.height(if (isCompactPortrait) 10.dp else 16.dp))
              Text(
                text = stringResource(R.string.app_name),
                style =
                  if (isCompactPortrait) MaterialTheme.typography.headlineLarge
                  else MaterialTheme.typography.displayLarge,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.splash_tagline),
                style =
                  if (isCompactPortrait) MaterialTheme.typography.bodyMedium
                  else MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
              )
            }

            SplashActionSection(
              hasSavedGame = hasSavedGame,
              trainerProfile = trainerProfile,
              compact = isCompactPortrait,
              onContinue = onContinue,
              onStartNew = onStartNew,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SplashEmblemOrb(
  orbScale: Float,
  size: androidx.compose.ui.unit.Dp,
) {
  Box(
    modifier =
      Modifier.size(size)
        .scale(orbScale)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            listOf(CrimsonOrb.copy(alpha = 0.35f), Color.Transparent)
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.app_icon_pokerealm),
      contentDescription = "PokéRealm emblem",
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(size * 0.81f).clip(CircleShape),
    )
  }
}

@Composable
private fun SplashActionSection(
  hasSavedGame: Boolean,
  trainerProfile: TrainerProfile?,
  compact: Boolean,
  onContinue: () -> Unit,
  onStartNew: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
  ) {
    if (hasSavedGame && trainerProfile != null) {
      Card(
        colors =
          CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
          ),
        border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.5f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(if (compact) 12.dp else 16.dp)) {
          Text(
            text = "Saved Trainer: ${trainerProfile.name}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              "Badges: ${trainerProfile.badges}/4 • Caught: ${trainerProfile.pokemonCaught} • Coins: ${trainerProfile.coins}",
            style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Button(
        onClick = onContinue,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = if (compact) 48.dp else 56.dp)
            .testTag("continue_adventure_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.continue_adventure),
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      OutlinedButton(
        onClick = onStartNew,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = if (compact) 48.dp else 52.dp)
            .testTag("start_new_journey_button"),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.new_adventure),
          color = Color.White,
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    } else {
      Button(
        onClick = onStartNew,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = if (compact) 48.dp else 56.dp)
            .testTag("start_new_journey_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
      ) {
        Icon(Icons.Filled.CatchingPokemon, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.new_adventure),
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

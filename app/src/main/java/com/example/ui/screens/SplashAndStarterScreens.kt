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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SeedCatalog
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.StarterCatalogConfig
import com.example.domain.model.TrainerProfile
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.pokemonTypeColor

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
      val safeHeight = maxHeight
      Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier =
            Modifier.widthIn(max = 560.dp)
              .fillMaxWidth()
              .heightIn(min = safeHeight)
              .padding(24.dp),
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
        ConnectivityBadge(isOnline = isOnline, isSyncing = isSyncing)
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
          modifier =
            Modifier.size(104.dp)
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
            modifier = Modifier.size(84.dp).clip(CircleShape),
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displayLarge,
          color = Color.White,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.splash_tagline),
          style = MaterialTheme.typography.bodyLarge,
          color = Color.White.copy(alpha = 0.82f),
          textAlign = TextAlign.Center,
        )
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Saved Trainer: ${trainerProfile.name}",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    "Badges: ${trainerProfile.badges}/4 • Caught: ${trainerProfile.pokemonCaught} • Coins: ${trainerProfile.coins}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Button(
            onClick = onContinue,
            modifier =
              Modifier.fillMaxWidth().height(56.dp).testTag("continue_adventure_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.continue_adventure),
              style = MaterialTheme.typography.titleMedium,
            )
          }

          OutlinedButton(
            onClick = onStartNew,
            modifier =
              Modifier.fillMaxWidth().height(52.dp).testTag("start_new_journey_button"),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.new_adventure),
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else {
          Button(
            onClick = onStartNew,
            modifier =
              Modifier.fillMaxWidth().height(56.dp).testTag("start_new_journey_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
          ) {
            Icon(Icons.Filled.CatchingPokemon, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.new_adventure),
              style = MaterialTheme.typography.titleMedium,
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
fun StarterSelectionScreen(
  starters: List<PokemonSpecies> =
    StarterCatalogConfig.filterEligibleStarters(SeedCatalog.initialSpecies.associateBy { it.id }),
  isSubmitting: Boolean = false,
  onBack: () -> Unit,
  onBeginJourney: (trainerName: String, starterSpeciesId: Int) -> Unit,
) {
  var selectedId by rememberSaveable { mutableIntStateOf(starters.firstOrNull { it.id == 4 }?.id ?: starters.firstOrNull()?.id ?: 4) }
  var trainerName by rememberSaveable { mutableStateOf("Ashwin") }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        IconButton(
          onClick = onBack,
          enabled = !isSubmitting,
          modifier = Modifier.testTag("starter_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = MaterialTheme.colorScheme.onBackground,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = stringResource(R.string.choose_starter_title),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.choose_starter_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(16.dp))
      OutlinedTextField(
        value = trainerName,
        onValueChange = { if (it.length <= 16) trainerName = it },
        label = { Text(stringResource(R.string.trainer_name_label)) },
        enabled = !isSubmitting,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("trainer_name_input"),
        shape = MaterialTheme.shapes.medium,
      )

      Spacer(modifier = Modifier.height(18.dp))
      starters.forEach { starter ->
        val isSelected = starter.id == selectedId
        val primaryType = starter.resolvedPrimaryType
        val typeColor = pokemonTypeColor(primaryType)
        Card(
          modifier =
            Modifier.fillMaxWidth()
              .padding(vertical = 6.dp)
              .clip(MaterialTheme.shapes.large)
              .clickable(enabled = !isSubmitting) { selectedId = starter.id }
              .testTag("starter_card_${starter.name}"),
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(
              containerColor =
                if (isSelected) typeColor.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surface
            ),
          border =
            BorderStroke(
              width = if (isSelected) 2.dp else 1.dp,
              color = if (isSelected) typeColor else MaterialTheme.colorScheme.outline,
            ),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PokemonArtwork(
              imageUrl = starter.resolvedArtworkUrl,
              name = starter.displayName,
              primaryType = primaryType,
              size = 84.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = starter.displayName,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = starter.paddedId,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isSelected) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = typeColor.copy(alpha = 0.22f),
                  ) {
                    Text(
                      text = "SELECTED",
                      style = MaterialTheme.typography.labelSmall,
                      color = typeColor,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TypeBadge(primaryType)
                starter.secondaryType?.let { TypeBadge(it) }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  "HP ${starter.baseHp ?: "—"} • ATK ${starter.baseAttack ?: "—"} • DEF ${starter.baseDefense ?: "—"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  "SPA ${starter.baseSpecialAttack ?: starter.baseAttack ?: "—"} • SPD ${starter.baseSpecialDefense ?: starter.baseDefense ?: "—"} • SPE ${starter.baseSpeed ?: "—"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              starter.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = desc,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))
      Button(
        onClick = { onBeginJourney(trainerName, selectedId) },
        enabled = !isSubmitting,
        modifier = Modifier.fillMaxWidth().height(56.dp).testTag("begin_journey_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
      ) {
        Icon(Icons.Filled.CatchingPokemon, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isSubmitting) "Starting Journey..." else stringResource(R.string.begin_journey),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

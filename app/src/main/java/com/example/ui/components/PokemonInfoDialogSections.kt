package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonMove
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpGreen
import com.example.ui.theme.HpRed
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor

@Composable
internal fun PokemonInfoHeader(
  mon: OwnedPokemon,
  paddedId: String,
  isLead: Boolean,
  primaryColor: Color,
  secondaryColor: Color,
  compact: Boolean = false,
  onDismiss: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors =
              listOf(
                primaryColor.copy(alpha = 0.34f),
                secondaryColor.copy(alpha = 0.22f),
                MaterialTheme.colorScheme.surface,
              )
          )
        )
        .padding(
          start = if (compact) 14.dp else 16.dp,
          end = 8.dp,
          top = if (compact) 8.dp else 12.dp,
          bottom = if (compact) 10.dp else 14.dp,
        )
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val emblemRadius = size.height * 0.48f
      val emblemCenter = Offset(size.width * 0.86f, size.height * 0.52f)
      drawCircle(
        color = primaryColor.copy(alpha = 0.11f),
        radius = emblemRadius,
        center = emblemCenter,
        style = Stroke(width = 8f),
      )
      drawLine(
        color = primaryColor.copy(alpha = 0.11f),
        start = Offset(emblemCenter.x - emblemRadius, emblemCenter.y),
        end = Offset(emblemCenter.x + emblemRadius, emblemCenter.y),
        strokeWidth = 6f,
      )
      drawCircle(
        color = primaryColor.copy(alpha = 0.14f),
        radius = emblemRadius * 0.28f,
        center = emblemCenter,
      )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f)),
          ) {
            Text(
              text = paddedId,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = adaptiveAccent(primaryColor),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }

          Surface(
            shape = RoundedCornerShape(50),
            color =
              when {
                isLead -> GoldenCompass.copy(alpha = 0.22f)
                mon.isInParty -> EmeraldMeadow.copy(alpha = 0.2f)
                else -> SapphireSky.copy(alpha = 0.2f)
              },
            border =
              BorderStroke(
                1.dp,
                when {
                  isLead -> GoldenCompass.copy(alpha = 0.7f)
                  mon.isInParty -> EmeraldMeadow.copy(alpha = 0.6f)
                  else -> SapphireSky.copy(alpha = 0.6f)
                },
              ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (isLead) {
                Icon(
                  imageVector = Icons.Filled.Star,
                  contentDescription = null,
                  tint = adaptiveAccent(GoldenCompass),
                  modifier = Modifier.size(13.dp),
                )
              }
              Text(
                text =
                  when {
                    isLead -> "PARTY LEAD"
                    mon.isInParty -> "IN PARTY"
                    else -> "PC STORAGE"
                  },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color =
                  when {
                    isLead -> adaptiveAccent(GoldenCompass)
                    mon.isInParty -> adaptiveAccent(EmeraldMeadow)
                    else -> adaptiveAccent(SapphireSky)
                  },
              )
            }
          }
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("close_pokemon_info_icon"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close Pokémon info",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))

      Row(
        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PokemonArtwork(
          imageUrl = mon.artworkUrl,
          name = mon.displayName,
          primaryType = mon.primaryType,
          size = if (compact) 62.dp else 104.dp,
        )
        Spacer(modifier = Modifier.width(if (compact) 10.dp else 12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
          Text(
            text = mon.displayName,
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = GoldenCompass,
            ) {
              Text(
                text = "Lv.${mon.level}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MidnightBg,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
              )
            }
            TypeBadge(mon.primaryType)
            mon.secondaryType?.let { TypeBadge(it) }
          }
        }
      }
    }
  }
}

@Composable
internal fun PokemonInfoFooter(
  primaryColor: Color,
  compact: Boolean = false,
  narrow: Boolean = false,
  onTransfer: (() -> Unit)?,
  onEvolveNow: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
        .padding(
          horizontal = if (narrow) 10.dp else 16.dp,
          vertical = if (compact) 8.dp else 12.dp,
        ),
    horizontalArrangement = Arrangement.spacedBy(if (narrow) 6.dp else 10.dp),
  ) {
    if (onTransfer != null) {
      OutlinedButton(
        onClick = onTransfer,
        border = BorderStroke(1.2.dp, CrimsonOrb.copy(alpha = 0.75f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonOrb),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        modifier =
          Modifier.weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("transfer_pokemon_info_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Transfer",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    if (onEvolveNow != null) {
      Button(
        onClick = onEvolveNow,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = GoldenCompass,
            contentColor = MidnightBg,
          ),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = if (narrow) 8.dp else 14.dp, vertical = 10.dp),
        modifier =
          Modifier.weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("evolve_now_info_button"),
      ) {
        Text(
          text = "Evolve",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
    val buttonTextColor = if (primaryColor.luminance() > 0.48f) MidnightBg else Color.White
    Button(
      onClick = onDismiss,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = primaryColor,
          contentColor = buttonTextColor,
        ),
      shape = RoundedCornerShape(14.dp),
      contentPadding = PaddingValues(horizontal = if (narrow) 10.dp else 20.dp, vertical = 10.dp),
      modifier =
        Modifier.weight(1f)
          .defaultMinSize(minHeight = 48.dp)
          .testTag("close_pokemon_info_button"),
    ) {
      Text(
        text = "Close",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

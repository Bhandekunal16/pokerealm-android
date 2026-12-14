package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.battle.StatusCondition
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpGreen
import com.example.ui.theme.HpRed
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.pokemonTypeColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PokemonInfoDialog(
  mon: OwnedPokemon,
  species: PokemonSpecies?,
  onDismiss: () -> Unit,
  onEvolveNow: (() -> Unit)? = null,
  onTransfer: (() -> Unit)? = null,
) {
  val primaryColor = pokemonTypeColor(mon.primaryType)
  val secondaryColor = mon.secondaryType?.let { pokemonTypeColor(it) } ?: primaryColor
  val paddedId = if (mon.speciesId < 1000) "#${mon.speciesId.toString().padStart(3, '0')}" else "#${mon.speciesId}"
  val isLead = mon.isInParty && mon.partySlot == 0
  val expFraction = (mon.exp.toFloat() / mon.expForNextLevel.coerceAtLeast(1).toFloat()).coerceIn(0.04f, 1f)
  val animatedExp by animateFloatAsState(
    targetValue = expFraction,
    animationSpec = tween(durationMillis = 420),
    label = "dialog_exp_anim",
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.65f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 20.dp)
          .widthIn(max = 520.dp)
          .heightIn(max = 760.dp)
          .testTag("pokemon_info_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Vibrant Type-Themed Hero Header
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
              .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp)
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
                    color = primaryColor,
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
                        tint = GoldenCompass,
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
                          isLead -> GoldenCompass
                          mon.isInParty -> EmeraldMeadow
                          else -> SapphireSky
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

            Spacer(modifier = Modifier.height(4.dp))

            Row(
              modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PokemonArtwork(
                imageUrl = mon.artworkUrl,
                name = mon.displayName,
                primaryType = mon.primaryType,
                size = 104.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = mon.displayName,
                  style = MaterialTheme.typography.headlineSmall,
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
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                  TypeBadge(mon.primaryType)
                  mon.secondaryType?.let { TypeBadge(it) }
                }
              }
            }
          }
        }

        // Scrollable Info Body
        Column(
          modifier =
            Modifier.weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Vitals: HP & EXP Card
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HpProgressBar(currentHp = mon.currentHp, maxHp = mon.maxHp, height = 10.dp, showLabel = true)

              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(8.dp)
                      .clip(RoundedCornerShape(50))
                      .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                  Box(
                    modifier =
                      Modifier.fillMaxHeight()
                        .fillMaxWidth(animatedExp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(SapphireSky, ExpCyan)))
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "EXP ${mon.exp} / ${mon.expForNextLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ExpCyan,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${(mon.expForNextLevel - mon.exp).coerceAtLeast(0)} to next Lv",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          // Ability, Status, Origin Biome & Evolution Pills
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (mon.statusCondition != StatusCondition.NONE) {
              InfoHighlightPill(
                icon = Icons.Filled.Bolt,
                label = "Status: ${mon.statusCondition.displayName}",
                accent = HpRed,
              )
            }
            InfoHighlightPill(
              icon = Icons.Filled.AutoAwesome,
              label = "Ability: ${mon.abilityName}",
              accent = EmeraldMeadow,
            )
            InfoHighlightPill(
              icon = Icons.Filled.Favorite,
              label = "Friendship: ${mon.friendship}/255",
              accent = CrimsonOrb,
            )
            InfoHighlightPill(
              icon = Icons.Filled.Explore,
              label = "Met in ${mon.caughtBiome}",
              accent = SapphireSky,
            )
            species?.resolvedEvolutions?.forEach { evo ->
              InfoHighlightPill(
                icon = Icons.Filled.Bolt,
                label = "Evo: ${evo.describe()}",
                accent = GoldenCompass,
              )
            }
          }

          // Combat Stats Breakdown
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Combat Stats",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              StatMeterRow(
                icon = Icons.Filled.Favorite,
                label = "Max HP",
                value = mon.maxHp,
                color = HpGreen,
              )
              StatMeterRow(
                icon = Icons.Filled.Bolt,
                label = "Attack",
                value = mon.attack,
                color = CrimsonOrb,
              )
              StatMeterRow(
                icon = Icons.Filled.Shield,
                label = "Defense",
                value = mon.defense,
                color = SapphireSky,
              )
              StatMeterRow(
                icon = Icons.Filled.AutoAwesome,
                label = "Sp. Atk",
                value = mon.specialAttack,
                color = Color(0xFFA855F7),
              )
              StatMeterRow(
                icon = Icons.Filled.Shield,
                label = "Sp. Def",
                value = mon.specialDefense,
                color = EmeraldMeadow,
              )
              StatMeterRow(
                icon = Icons.Filled.Speed,
                label = "Speed",
                value = mon.speed,
                color = GoldenCompass,
              )
            }
          }

          // Known Moves Cards
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryColor)
              )
              Text(
                text = "Known Moves (${mon.moves.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            if (mon.moves.isEmpty()) {
              Text(
                text = "No moves learned yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              mon.moves.forEach { move ->
                MoveInfoCard(move = move)
              }
            }
          }
        }

        // Action Footer
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
              .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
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
              contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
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
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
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
    }
  }
}

@Composable
private fun InfoHighlightPill(
  icon: ImageVector,
  label: String,
  accent: Color,
) {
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
        tint = accent,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = accent,
      )
    }
  }
}

@Composable
private fun StatMeterRow(
  icon: ImageVector,
  label: String,
  value: Int,
  color: Color,
) {
  val fraction = (value.toFloat() / 140f).coerceIn(0.08f, 1f)
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = color,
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
      color = color,
      modifier = Modifier.width(34.dp),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoveInfoCard(move: PokemonMove) {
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
private fun MoveMetricChip(text: String, tint: Color) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = tint.copy(alpha = 0.16f),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = tint,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}

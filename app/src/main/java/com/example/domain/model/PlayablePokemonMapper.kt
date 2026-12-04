package com.example.domain.model

import com.example.domain.battle.StatusCondition
import com.example.domain.battle.TrainerBattleMember
import kotlin.math.roundToInt

/**
 * Safely converts any [PokemonSpecies] (including partial catalog records missing stats, moves,
 * sprites, abilities, or evolution links) into playable battle & team stats without altering or
 * fabricating fields on the raw catalog [PokemonSpecies].
 */
object PlayablePokemonMapper {
  private const val FALLBACK_HP = 52
  private const val FALLBACK_ATTACK = 55
  private const val FALLBACK_DEFENSE = 52
  private const val FALLBACK_SPEED = 54
  private const val FALLBACK_BASE_EXP = 64
  private const val FALLBACK_CATCH_RATE = 75

  fun baseHp(species: PokemonSpecies): Int = species.baseHp?.coerceAtLeast(10) ?: FALLBACK_HP

  fun baseAttack(species: PokemonSpecies): Int = species.baseAttack?.coerceAtLeast(10) ?: FALLBACK_ATTACK

  fun baseDefense(species: PokemonSpecies): Int = species.baseDefense?.coerceAtLeast(10) ?: FALLBACK_DEFENSE

  fun baseSpecialAttack(species: PokemonSpecies): Int =
    species.baseSpecialAttack?.coerceAtLeast(10) ?: baseAttack(species)

  fun baseSpecialDefense(species: PokemonSpecies): Int =
    species.baseSpecialDefense?.coerceAtLeast(10) ?: baseDefense(species)

  fun baseSpeed(species: PokemonSpecies): Int = species.baseSpeed?.coerceAtLeast(10) ?: FALLBACK_SPEED

  fun baseExp(species: PokemonSpecies): Int = species.baseExp?.coerceAtLeast(25) ?: FALLBACK_BASE_EXP

  fun catchRate(species: PokemonSpecies): Int = (species.catchRate ?: FALLBACK_CATCH_RATE).coerceIn(15, 255)

  fun primaryType(species: PokemonSpecies): String = species.primaryType?.takeIf { it.isNotBlank() } ?: "normal"

  fun abilityName(species: PokemonSpecies): String =
    species.abilities.firstOrNull()?.name?.takeIf { it.isNotBlank() } ?: "Keen Eye"

  fun calcStat(base: Int, level: Int, isHp: Boolean): Int {
    return if (isHp) {
      (((base * 2 + 24) * level) / 100f).roundToInt() + level + 12
    } else {
      (((base * 2 + 18) * level) / 100f).roundToInt() + 6
    }
  }

  fun normalizeMoveMetadata(move: PokemonMove): PokemonMove {
    val key = move.name.trim().lowercase()
    val resolvedPriority =
      if (move.priority != 0) move.priority
      else when (key) {
        "extreme speed" -> 2
        "quick attack", "aqua jet", "mach punch", "bullet punch", "ice shard", "shadow sneak", "sucker punch" -> 1
        else -> 0
      }

    val resolvedNeverMisses =
      move.neverMisses || key in setOf("swift", "aerial ace", "magical leaf", "shock wave", "shadow punch")

    val (resolvedStatus, resolvedChance) =
      if (move.inflictedStatus != null && move.statusChancePercent > 0) {
        move.inflictedStatus to move.statusChancePercent
      } else {
        when (key) {
          "ember", "flame burst", "flame wheel", "flamethrower", "fire blast", "fire fang", "flare blitz" ->
            StatusCondition.BURN to 10
          "will-o-wisp" -> StatusCondition.BURN to 100
          "thunder shock", "thunderbolt", "spark" -> StatusCondition.PARALYSIS to 10
          "thunder", "lick", "body slam", "discharge" -> StatusCondition.PARALYSIS to 30
          "thunder wave" -> StatusCondition.PARALYSIS to 100
          "ice beam", "blizzard", "ice fang" -> StatusCondition.FREEZE to 10
          "sludge bomb", "sludge wave", "poison sting", "poison jab" -> StatusCondition.POISON to 30
          "toxic", "poison powder" -> StatusCondition.POISON to 100
          "hypnosis", "sleep powder" -> StatusCondition.SLEEP to 100
          else -> null to 0
        }
      }

    val safeMaxPp = move.maxPp.coerceAtLeast(1)
    return move.copy(
      power = move.power.coerceAtLeast(0),
      accuracy = move.accuracy.coerceIn(0, 100),
      maxPp = safeMaxPp,
      currentPp = move.currentPp.coerceIn(0, safeMaxPp),
      priority = resolvedPriority,
      inflictedStatus = resolvedStatus,
      statusChancePercent = resolvedChance,
      neverMisses = resolvedNeverMisses,
      learnLevel = move.learnLevel.coerceIn(1, 100),
    )
  }

  fun playableMovesFallback(species: PokemonSpecies): List<PokemonMove> {
    val type = primaryType(species)
    val typeLabel = type.replaceFirstChar { it.uppercase() }
    return listOf(
      PokemonMove(
        name = "Tackle",
        type = "normal",
        power = 40,
        accuracy = 100,
        maxPp = 35,
        currentPp = 35,
        category = "Physical",
        description = "A full-body charge attack.",
      ),
      PokemonMove(
        name = "$typeLabel Pulse",
        type = type,
        power = 55,
        accuracy = 100,
        maxPp = 20,
        currentPp = 20,
        category = "Special",
        description = "Channels $type energy at the opponent.",
      ),
    )
  }

  fun playableMoves(species: PokemonSpecies, level: Int = 100): List<PokemonMove> {
    if (species.learnableMoves.isEmpty()) {
      return playableMovesFallback(species)
    }
    return com.example.domain.progression.MoveLearningEngine.movesForLevel(species, level)
  }

  fun toOwnedPokemon(
    species: PokemonSpecies,
    level: Int,
    inParty: Boolean,
    slot: Int,
    biome: String,
  ): OwnedPokemon {
    val maxHp = calcStat(baseHp(species), level, isHp = true)
    val art = species.artworkUrl?.takeIf { it.isNotBlank() } ?: species.spriteUrl.orEmpty()
    val sprite = species.spriteUrl?.takeIf { it.isNotBlank() } ?: art
    val atk = calcStat(baseAttack(species), level, isHp = false)
    val def = calcStat(baseDefense(species), level, isHp = false)
    val spAtk = calcStat(baseSpecialAttack(species), level, isHp = false)
    val spDef = calcStat(baseSpecialDefense(species), level, isHp = false)
    val spd = calcStat(baseSpeed(species), level, isHp = false)
    return OwnedPokemon(
      speciesId = species.id,
      speciesName = species.name,
      level = level,
      exp = 0,
      currentHp = maxHp,
      maxHp = maxHp,
      attack = atk,
      defense = def,
      speed = spd,
      primaryType = primaryType(species),
      secondaryType = species.secondaryType,
      spriteUrl = sprite,
      artworkUrl = art,
      abilityName = abilityName(species),
      moves = playableMoves(species, level),
      isInParty = inParty,
      partySlot = slot,
      caughtBiome = biome,
      specialAttack = spAtk,
      specialDefense = spDef,
      statusCondition = StatusCondition.NONE,
    )
  }

  fun toTrainerBattleMember(
    species: PokemonSpecies,
    level: Int,
  ): TrainerBattleMember {
    val maxHp = calcStat(baseHp(species), level, isHp = true)
    return TrainerBattleMember(
      species = species,
      level = level,
      currentHp = maxHp,
      maxHp = maxHp,
      attack = calcStat(baseAttack(species), level, isHp = false),
      defense = calcStat(baseDefense(species), level, isHp = false),
      specialAttack = calcStat(baseSpecialAttack(species), level, isHp = false),
      specialDefense = calcStat(baseSpecialDefense(species), level, isHp = false),
      speed = calcStat(baseSpeed(species), level, isHp = false),
      abilityName = abilityName(species),
      moves = playableMoves(species, level),
    )
  }

  fun toBattleState(
    species: PokemonSpecies,
    level: Int,
    zoneName: String,
    isTrainerBattle: Boolean,
    trainerName: String?,
    activePartyIndex: Int,
    weather: WeatherState = WeatherState.CLEAR,
    trainerRoster: List<TrainerBattleMember> = emptyList(),
  ): BattleState {
    val activeMember = trainerRoster.firstOrNull { !it.isFainted } ?: toTrainerBattleMember(species, level)
    val effectiveRoster = if (isTrainerBattle && trainerRoster.isNotEmpty()) trainerRoster else emptyList()
    val effectiveEnemyIndex =
      if (effectiveRoster.isNotEmpty()) effectiveRoster.indexOfFirst { !it.isFainted }.coerceAtLeast(0)
      else 0

    return BattleState(
      isTrainerBattle = isTrainerBattle,
      trainerName = trainerName,
      zoneName = zoneName,
      enemySpecies = activeMember.species,
      enemyLevel = activeMember.level,
      enemyCurrentHp = activeMember.currentHp,
      enemyMaxHp = activeMember.maxHp,
      enemyAttack = activeMember.attack,
      enemyDefense = activeMember.defense,
      enemySpeed = activeMember.speed,
      enemyMoves = activeMember.moves,
      activePartyIndex = activePartyIndex,
      subMenu = BattleSubMenu.MAIN,
      battleLog =
        if (isTrainerBattle) {
          "${trainerName.orEmpty()} challenges you with ${activeMember.species.displayName}!"
        } else {
          "A wild ${activeMember.species.displayName} (Lv.${activeMember.level}) appeared!"
        },
      enemySpecialAttack = activeMember.specialAttack,
      enemySpecialDefense = activeMember.specialDefense,
      enemyAbilityName = activeMember.abilityName,
      enemyStatus = activeMember.status,
      enemySleepTurnsRemaining = activeMember.sleepTurnsRemaining,
      enemyAttackStage = activeMember.attackStage,
      enemyRoster = effectiveRoster,
      activeEnemyIndex = effectiveEnemyIndex,
      weather = weather,
    )
  }
}

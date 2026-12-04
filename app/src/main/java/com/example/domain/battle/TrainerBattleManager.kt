package com.example.domain.battle

import com.example.data.local.SeedCatalog
import com.example.domain.model.AdventureBattleRequest
import com.example.domain.model.BattleState
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.WorldZone

data class TrainerRosterSlotSpec(
  val speciesId: Int,
  val level: Int,
)

object TrainerBattleManager {

  fun classicBossSpecsForZone(zone: WorldZone): List<TrainerRosterSlotSpec> =
    when (zone.id) {
      "verdant_meadow" ->
        listOf(
          TrainerRosterSlotSpec(speciesId = 19, level = 6),
          TrainerRosterSlotSpec(speciesId = zone.bossSpeciesId, level = zone.bossLevel),
        )
      "sapphire_coast" ->
        listOf(
          TrainerRosterSlotSpec(speciesId = 60, level = 10),
          TrainerRosterSlotSpec(speciesId = zone.bossSpeciesId, level = zone.bossLevel),
        )
      "mystic_ruins" ->
        listOf(
          TrainerRosterSlotSpec(speciesId = 64, level = 15),
          TrainerRosterSlotSpec(speciesId = zone.bossSpeciesId, level = zone.bossLevel),
        )
      "ember_ridge" ->
        listOf(
          TrainerRosterSlotSpec(speciesId = 75, level = 20),
          TrainerRosterSlotSpec(speciesId = 59, level = 22),
          TrainerRosterSlotSpec(speciesId = zone.bossSpeciesId, level = zone.bossLevel),
        )
      else -> listOf(TrainerRosterSlotSpec(speciesId = zone.bossSpeciesId, level = zone.bossLevel))
    }

  suspend fun buildClassicBossRoster(
    zone: WorldZone,
    speciesLookup: suspend (Int) -> PokemonSpecies?,
  ): List<TrainerBattleMember> {
    val specs = classicBossSpecsForZone(zone)
    return specs.mapNotNull { slot ->
      val species =
        speciesLookup(slot.speciesId)
          ?: SeedCatalog.initialSpecies.firstOrNull { it.id == slot.speciesId }
          ?: return@mapNotNull null
      PlayablePokemonMapper.toTrainerBattleMember(species, slot.level)
    }
  }

  suspend fun buildAdventureTrainerRoster(
    request: AdventureBattleRequest,
    speciesLookup: suspend (Int) -> PokemonSpecies?,
  ): List<TrainerBattleMember> {
    if (!request.isTrainerBattle) return emptyList()
    val leadSupportId =
      when {
        request.species.id != 17 && request.level < 14 -> 16
        request.species.id != 75 && request.level in 14..19 -> 74
        request.species.id != 59 -> 58
        else -> 18
      }
    val supportSpecies =
      speciesLookup(leadSupportId)
        ?: SeedCatalog.initialSpecies.firstOrNull { it.id == leadSupportId }
    val supportLevel = (request.level - 2).coerceAtLeast(3)
    return buildList {
      if (supportSpecies != null && supportSpecies.id != request.species.id) {
        add(PlayablePokemonMapper.toTrainerBattleMember(supportSpecies, supportLevel))
      }
      add(PlayablePokemonMapper.toTrainerBattleMember(request.species, request.level))
    }
  }

  fun syncActiveEnemyToRoster(battle: BattleState): List<TrainerBattleMember> {
    if (battle.enemyRoster.isEmpty()) return emptyList()
    val idx = battle.activeEnemyIndex
    if (idx !in battle.enemyRoster.indices) return battle.enemyRoster
    return battle.enemyRoster.mapIndexed { i, member ->
      if (i == idx) {
        member.copy(
          currentHp = battle.enemyCurrentHp.coerceIn(0, member.maxHp),
          moves = battle.enemyMoves,
          status = battle.enemyStatus,
          sleepTurnsRemaining = battle.enemySleepTurnsRemaining,
          attackStage = battle.enemyAttackStage,
        )
      } else {
        member
      }
    }
  }

  fun nextEligibleIndex(roster: List<TrainerBattleMember>): Int =
    roster.indexOfFirst { !it.isFainted }

  fun remainingAliveCount(battle: BattleState): Int =
    if (battle.enemyRoster.isNotEmpty()) {
      syncActiveEnemyToRoster(battle).count { !it.isFainted }
    } else {
      if (battle.enemyCurrentHp > 0) 1 else 0
    }

  fun isTrainerDefeated(roster: List<TrainerBattleMember>, fallbackEnemyHp: Int): Boolean =
    if (roster.isNotEmpty()) roster.all { it.isFainted } else fallbackEnemyHp <= 0

  fun activateEnemyMember(
    battle: BattleState,
    roster: List<TrainerBattleMember>,
    memberIndex: Int,
  ): BattleState {
    val nextMember = roster.getOrNull(memberIndex) ?: return battle
    return battle.copy(
      enemySpecies = nextMember.species,
      enemyLevel = nextMember.level,
      enemyCurrentHp = nextMember.currentHp,
      enemyMaxHp = nextMember.maxHp,
      enemyAttack = nextMember.attack,
      enemyDefense = nextMember.defense,
      enemySpecialAttack = nextMember.specialAttack,
      enemySpecialDefense = nextMember.specialDefense,
      enemySpeed = nextMember.speed,
      enemyAbilityName = nextMember.abilityName,
      enemyMoves = nextMember.moves,
      enemyStatus = nextMember.status,
      enemySleepTurnsRemaining = nextMember.sleepTurnsRemaining,
      enemyAttackStage = 0,
      enemyRoster = roster,
      activeEnemyIndex = memberIndex,
    )
  }
}

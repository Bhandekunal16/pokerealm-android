package com.example.domain.battle

import com.example.domain.model.AdventureBattleRequest
import com.example.domain.model.BattleState
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.WorldZone

data class TrainerRosterSlotSpec(
  val speciesId: Int,
  val level: Int,
)

data class NpcTrainerBattleProfile(
  val npcId: String,
  val introLine: String,
  val team: List<TrainerRosterSlotSpec>,
) {
  val leadSlot: TrainerRosterSlotSpec
    get() = team.first()
}

object TrainerBattleManager {

  fun npcTrainerProfile(npcId: String): NpcTrainerBattleProfile? =
    when (npcId) {
      "npc_ranger_rowan" ->
        NpcTrainerBattleProfile(
          npcId = npcId,
          introLine = "Let's test your squad in a friendly 1v1 Ranger spar!",
          team = listOf(TrainerRosterSlotSpec(16, 5), TrainerRosterSlotSpec(25, 6)),
        )
      "npc_explorer_pip" ->
        NpcTrainerBattleProfile(
          npcId = npcId,
          introLine = "Wait—my trail team is itching for a real battle!",
          team = listOf(TrainerRosterSlotSpec(10, 5), TrainerRosterSlotSpec(1, 7)),
        )
      "npc_mariner_cora" ->
        NpcTrainerBattleProfile(
          npcId = npcId,
          introLine = "The tide's high! Can your Pokémon weather my coastal pair?",
          team = listOf(TrainerRosterSlotSpec(60, 9), TrainerRosterSlotSpec(54, 11)),
        )
      "npc_diver_kai" ->
        NpcTrainerBattleProfile(
          npcId = npcId,
          introLine = "I trained deep beneath the reef—show me your best strategy!",
          team = listOf(TrainerRosterSlotSpec(129, 10), TrainerRosterSlotSpec(130, 14)),
        )
      "npc_climber_nora" ->
        NpcTrainerBattleProfile(
          npcId = npcId,
          introLine = "Only tough trainers reach this ridge. Ready for a match?",
          team = listOf(TrainerRosterSlotSpec(74, 13), TrainerRosterSlotSpec(75, 16)),
        )
      "npc_scholar_lyra" ->
        NpcTrainerBattleProfile(
          npcId = npcId,
          introLine = "Theory is nothing without practice—let's duel!",
          team = listOf(TrainerRosterSlotSpec(63, 14), TrainerRosterSlotSpec(64, 17)),
        )
      "npc_researcher_mira" ->
        NpcTrainerBattleProfile(
          npcId = npcId,
          introLine = "Help me gather field battle data with a 1v1 match!",
          team = listOf(TrainerRosterSlotSpec(92, 16), TrainerRosterSlotSpec(93, 19)),
        )
      "npc_elder_solon" ->
        NpcTrainerBattleProfile(
          npcId = npcId,
          introLine = "Prove your resolve against my veteran team!",
          team =
            listOf(
              TrainerRosterSlotSpec(133, 18),
              TrainerRosterSlotSpec(59, 21),
              TrainerRosterSlotSpec(65, 23),
            ),
        )
      else -> null
    }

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
      val species = speciesLookup(slot.speciesId) ?: return@mapNotNull null
      PlayablePokemonMapper.toTrainerBattleMember(species, slot.level)
    }
  }

  suspend fun buildAdventureTrainerRoster(
    request: AdventureBattleRequest,
    speciesLookup: suspend (Int) -> PokemonSpecies?,
  ): List<TrainerBattleMember> {
    if (!request.isTrainerBattle) return emptyList()
    if (request.customRosterSpeciesLevels.isNotEmpty()) {
      val explicit =
        request.customRosterSpeciesLevels.mapNotNull { (speciesId, slotLevel) ->
          val species = speciesLookup(speciesId) ?: return@mapNotNull null
          PlayablePokemonMapper.toTrainerBattleMember(species, slotLevel.coerceAtLeast(1))
        }
      if (explicit.isNotEmpty()) return explicit
    }
    val leadSupportId =
      when {
        request.species.id != 17 && request.level < 14 -> 16
        request.species.id != 75 && request.level in 14..19 -> 74
        request.species.id != 59 -> 58
        else -> 18
      }
    val supportSpecies = speciesLookup(leadSupportId)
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

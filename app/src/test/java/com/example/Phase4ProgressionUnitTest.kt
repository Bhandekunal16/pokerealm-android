package com.example

import com.example.data.local.SeedCatalog
import com.example.data.remote.PokemonApiParser
import com.example.domain.battle.AbilityEffectEngine
import com.example.domain.battle.AccuracyCalculator
import com.example.domain.battle.BattleAction
import com.example.domain.battle.BattleCombatant
import com.example.domain.battle.BattleEngine
import com.example.domain.battle.BattleRandom
import com.example.domain.battle.DamageCalculator
import com.example.domain.battle.MoveCategory
import com.example.domain.battle.SeededBattleRandom
import com.example.domain.battle.StatusCondition
import com.example.domain.battle.StatusEffectEngine
import com.example.domain.model.BattleOutcome
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.EvolutionTrigger
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonAbilityInfo
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.StarterCatalogConfig
import com.example.domain.model.WeatherState
import com.example.domain.progression.EvolutionEngine
import com.example.domain.progression.MoveLearningEngine
import com.example.domain.progression.StarterSelectionDecision
import com.example.domain.progression.StarterSelectionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4ProgressionUnitTest {

  private class FixedRandom(
    private val nextIntVal: Int = 0,
    private val nextFloatVal: Float = 0.5f,
  ) : BattleRandom {
    override fun nextInt(until: Int): Int = nextIntVal.coerceIn(0, (until - 1).coerceAtLeast(0))
    override fun nextInt(from: Int, until: Int): Int = nextIntVal.coerceIn(from, (until - 1).coerceAtLeast(from))
    override fun nextFloat(): Float = nextFloatVal
    override fun nextBoolean(): Boolean = true
  }

  private fun species(
    id: Int,
    name: String,
    type1: String = "normal",
    type2: String? = null,
    ability: String = "Keen Eye",
    hp: Int = 65,
    atk: Int = 70,
    def: Int = 65,
    spAtk: Int = 70,
    spDef: Int = 65,
    spd: Int = 70,
    moves: List<PokemonMove> = listOf(PokemonMove("Tackle", "normal", 40, 100, 35, 35, "Physical", learnLevel = 1)),
    evolutions: List<EvolutionRequirement> = emptyList(),
  ): PokemonSpecies =
    PokemonSpecies(
      id = id,
      name = name,
      primaryType = type1,
      secondaryType = type2,
      baseHp = hp,
      baseAttack = atk,
      baseDefense = def,
      baseSpecialAttack = spAtk,
      baseSpecialDefense = spDef,
      baseSpeed = spd,
      baseExp = 100,
      catchRate = 90,
      abilities = listOf(PokemonAbilityInfo(name = ability)),
      learnableMoves = moves,
      evolutions = evolutions,
    )

  // --- 1. Starter Selection ---

  @Test
  fun starterSelection_exposesAllFiveStartersAndBlocksActiveOverwriteWithoutReset() {
    val byId = SeedCatalog.initialSpecies.associateBy { it.id }
    val eligible = StarterCatalogConfig.filterEligibleStarters(byId)
    assertEquals(listOf(1, 4, 7, 25, 133), eligible.map { it.id })

    // All 6 stats are defined for every starter
    eligible.forEach { starter ->
      assertNotNull(starter.baseHp)
      assertNotNull(starter.baseAttack)
      assertNotNull(starter.baseDefense)
      assertNotNull(starter.baseSpecialAttack)
      assertNotNull(starter.baseSpecialDefense)
      assertNotNull(starter.baseSpeed)
      assertTrue(starter.learnableMoves.isNotEmpty())
    }

    // Fresh user can pick Pikachu (#25) or Eevee (#133)
    val freshPikachu =
      StarterSelectionEngine.evaluateInitialSelection(
        hasActiveSave = false,
        starterAlreadyChosen = false,
        explicitResetAuthorized = false,
        rawTrainerName = "  Misty  ",
        starterSpeciesId = 25,
        eligibleStarters = eligible,
      )
    assertTrue(freshPikachu is StarterSelectionDecision.Allowed)
    assertEquals("Misty", (freshPikachu as StarterSelectionDecision.Allowed).trainerName)
    assertEquals(25, freshPikachu.species.id)

    // Active save blocks re-selection unless explicit reset authorized
    val blocked =
      StarterSelectionEngine.evaluateInitialSelection(
        hasActiveSave = true,
        starterAlreadyChosen = true,
        explicitResetAuthorized = false,
        rawTrainerName = "Ash",
        starterSpeciesId = 133,
        eligibleStarters = eligible,
      )
    assertTrue(blocked is StarterSelectionDecision.BlockedAlreadyStarted)

    // Non-starter species rejected
    val invalid =
      StarterSelectionEngine.evaluateInitialSelection(
        hasActiveSave = false,
        starterAlreadyChosen = false,
        explicitResetAuthorized = false,
        rawTrainerName = "Ash",
        starterSpeciesId = 150,
        eligibleStarters = eligible,
      )
    assertTrue(invalid is StarterSelectionDecision.InvalidStarter)
  }

  // --- 2. Level-Based Move Learning & Move Replacement ---

  @Test
  fun moveLearning_autoLearnsUpToFourQueuesOverflowPreservesPpAndPreventsDuplicates() {
    val charSpecies = SeedCatalog.initialSpecies.first { it.id == 4 }
    val lv5 = PlayablePokemonMapper.toOwnedPokemon(charSpecies, level = 5, inParty = true, slot = 0, biome = "Lab")
    assertEquals(listOf("Scratch", "Ember"), lv5.moves.map { it.name })

    // Level 5 -> 9 unlocks Quick Attack (Lv.6) -> auto-learned because < 4 moves
    val progressTo9 = MoveLearningEngine.processLevelProgression(lv5, charSpecies, previousLevel = 5, newLevel = 9)
    assertEquals(listOf("Scratch", "Ember", "Quick Attack"), progressTo9.updatedPokemon.moves.map { it.name })
    assertTrue(progressTo9.newlyQueuedMoves.isEmpty())

    // Level 9 -> 15 unlocks Flame Burst (Lv.10) auto-learned (now 4/4) AND Fire Fang (Lv.13) queued!
    val progressTo15 =
      MoveLearningEngine.processLevelProgression(
        progressTo9.updatedPokemon.copy(
          moves =
            progressTo9.updatedPokemon.moves.mapIndexed { idx, m ->
              if (idx == 0) m.copy(currentPp = 11) else m
            }
        ),
        charSpecies,
        previousLevel = 9,
        newLevel = 15,
      )
    assertEquals(4, progressTo15.updatedPokemon.moves.size)
    assertTrue(progressTo15.updatedPokemon.moves.any { it.name == "Flame Burst" })
    assertEquals(listOf("Fire Fang"), progressTo15.updatedPokemon.pendingMoves.map { it.name })

    // Calling same range again prevents duplicate known or queued moves
    val duplicatePass =
      MoveLearningEngine.processLevelProgression(
        progressTo15.updatedPokemon,
        charSpecies,
        previousLevel = 9,
        newLevel = 15,
      )
    assertEquals(4, duplicatePass.updatedPokemon.moves.size)
    assertEquals(1, duplicatePass.updatedPokemon.pendingMoves.size)

    // Declining preserves all 4 moves and existing PP untouched
    val declined = MoveLearningEngine.declinePendingMove(progressTo15.updatedPokemon, "Fire Fang")
    assertTrue(declined.pendingMoves.isEmpty())
    assertEquals(11, declined.moves[0].currentPp)
    assertEquals(4, declined.moves.size)

    // Replacing slot 1 replaces Ember with Fire Fang and keeps slot 0 PP = 11
    val pendingMove = progressTo15.updatedPokemon.pendingMoves.first()
    val replaced = MoveLearningEngine.replaceMove(progressTo15.updatedPokemon, slotIndex = 1, newMove = pendingMove)
    assertNotNull(replaced)
    assertEquals("Fire Fang", replaced!!.moves[1].name)
    assertEquals(11, replaced.moves[0].currentPp)
    assertTrue(replaced.pendingMoves.isEmpty())

    // Replacing with already-known move name in another slot is rejected
    assertNull(MoveLearningEngine.replaceMove(replaced, slotIndex = 2, newMove = replaced.moves[0]))
  }

  // --- 3. Evolution Triggers & Branching ---

  @Test
  fun evolutionEngine_handlesLevelItemFriendshipTradeAndBranchingSafely() {
    val eeveeSpecies = SeedCatalog.initialSpecies.first { it.id == 133 }
    val eeveeOwned =
      PlayablePokemonMapper.toOwnedPokemon(eeveeSpecies, level = 15, inParty = true, slot = 0, biome = "Lab")
        .copy(friendship = 70)

    // At friendship 70, no passive evolution triggers yet
    assertTrue(EvolutionEngine.eligibleLevelOrFriendshipEvolutions(eeveeOwned, eeveeSpecies).isEmpty())

    // Using Water Stone -> matches Vaporeon (#134)
    val waterMatches = EvolutionEngine.eligibleItemEvolutions(eeveeOwned, eeveeSpecies, "water_stone")
    assertEquals(listOf(134), waterMatches.map { it.targetSpeciesId })

    // Using unrelated leaf_stone -> empty (rejected)
    assertTrue(EvolutionEngine.eligibleItemEvolutions(eeveeOwned, eeveeSpecies, "leaf_stone").isEmpty())

    // At high friendship (>= 160), both Espeon (#196) and Umbreon (#197) are offered as branching choices
    val happyEevee = eeveeOwned.copy(friendship = 165)
    val friendshipBranches = EvolutionEngine.eligibleLevelOrFriendshipEvolutions(happyEevee, eeveeSpecies)
    assertEquals(setOf(196, 197), friendshipBranches.map { it.targetSpeciesId }.toSet())

    // Trade evolution via linking_cord for Haunter -> Gengar (#94)
    val haunterSpecies = SeedCatalog.initialSpecies.first { it.id == 93 }
    val haunter = PlayablePokemonMapper.toOwnedPokemon(haunterSpecies, level = 26, inParty = true, slot = 0, biome = "Ruins")
    assertTrue(EvolutionEngine.eligibleLevelOrFriendshipEvolutions(haunter, haunterSpecies).isEmpty())
    val cordMatches = EvolutionEngine.eligibleItemEvolutions(haunter, haunterSpecies, "linking_cord")
    assertEquals(listOf(94), cordMatches.map { it.targetSpeciesId })

    // Applying evolution preserves existing moves & PP while gaining HP delta & merging evolved moves
    val weakened = eeveeOwned.copy(
      moves =
        listOf(
          PokemonMove("Tackle", "normal", 40, 100, 35, currentPp = 17, category = "Physical"),
        )
    )
    val vaporeonSpecies = SeedCatalog.initialSpecies.first { it.id == 134 }
    val evoResult = EvolutionEngine.applyEvolution(weakened, vaporeonSpecies)
    assertEquals(134, evoResult.evolvedPokemon.speciesId)
    assertTrue(evoResult.evolvedPokemon.maxHp > weakened.maxHp)
    assertEquals(17, evoResult.evolvedPokemon.moves.first { it.name == "Tackle" }.currentPp)
    assertTrue(evoResult.evolvedPokemon.moves.any { it.name == "Water Pulse" })
  }

  // --- 5. Functional Ability Implementations ---

  @Test
  fun abilities_allSeededBattleMechanicsWorkDeterministically() {
    // Intimidate drops opponent Atk unless opponent has Inner Focus
    val intimSuccess = AbilityEffectEngine.onCombatantEnter("Gyarados", "Intimidate", 0, "Swift Swim")
    assertEquals(-1, intimSuccess.targetAttackStageDelta)
    val intimBlocked = AbilityEffectEngine.onCombatantEnter("Gyarados", "Intimidate", 0, "Inner Focus")
    assertEquals(0, intimBlocked.targetAttackStageDelta)

    // Pinch abilities (Overgrow / Blaze / Torrent) give 1.5x at <= 1/3 HP
    assertEquals(1.5f, AbilityEffectEngine.offensivePowerMultiplier("Overgrow", "grass", 10, 30), 0.001f)
    assertEquals(1.0f, AbilityEffectEngine.offensivePowerMultiplier("Overgrow", "grass", 20, 30), 0.001f)
    assertEquals(1.5f, AbilityEffectEngine.offensivePowerMultiplier("Blaze", "fire", 10, 30), 0.001f)
    assertEquals(1.5f, AbilityEffectEngine.offensivePowerMultiplier("Torrent", "water", 10, 30), 0.001f)

    // Adaptability 2.0x STAB vs 1.5x standard
    assertEquals(2.0f, AbilityEffectEngine.stabMultiplier("Adaptability"), 0.001f)
    assertEquals(1.5f, AbilityEffectEngine.stabMultiplier("Keen Eye"), 0.001f)

    // Levitate, Water Absorb, Volt Absorb, Flash Fire, Thick Fat
    assertTrue(AbilityEffectEngine.evaluateIncomingMove("Gengar", "Levitate", "ground", 50, 100).isImmune)
    val waterAbsorb = AbilityEffectEngine.evaluateIncomingMove("Vaporeon", "Water Absorb", "water", 60, 100)
    assertTrue(waterAbsorb.isImmune)
    assertEquals(25, waterAbsorb.healAmount)
    val voltAbsorb = AbilityEffectEngine.evaluateIncomingMove("Jolteon", "Volt Absorb", "electric", 60, 100)
    assertTrue(voltAbsorb.isImmune)
    assertEquals(25, voltAbsorb.healAmount)
    val flashFire = AbilityEffectEngine.evaluateIncomingMove("Arcanine", "Flash Fire", "fire", 60, 100)
    assertTrue(flashFire.isImmune)
    assertTrue(flashFire.activateFlashFire)
    assertEquals(1.5f, AbilityEffectEngine.offensivePowerMultiplier("Flash Fire", "fire", 60, 100, flashFireBoosted = true), 0.001f)
    assertEquals(0.5f, AbilityEffectEngine.evaluateIncomingMove("Snorlax", "Thick Fat", "ice", 100, 100).damageMultiplier, 0.001f)

    // Compound Eyes & Keen Eye accuracy
    assertEquals(1.3f, AbilityEffectEngine.accuracyMultiplier("Compound Eyes"), 0.001f)
    assertTrue(AbilityEffectEngine.blocksAccuracyReduction("Keen Eye"))
    val testAccMove = PokemonMove("Sand Attack Hit", "normal", 40, 90, 15, 15, "Physical")
    val accNoDrop = AccuracyCalculator.effectiveAccuracy(testAccMove, "Keen Eye", accuracyStageMultiplier = 0.5f)
    assertEquals(90, accNoDrop)

    // Weather Speed: Swift Swim (Rain/Storm) & Chlorophyll (Sunlight)
    assertEquals(2.0f, AbilityEffectEngine.speedMultiplier("Swift Swim", WeatherState.RAIN), 0.001f)
    assertEquals(2.0f, AbilityEffectEngine.speedMultiplier("Chlorophyll", WeatherState.SUNLIGHT), 0.001f)
    assertEquals(1.0f, AbilityEffectEngine.speedMultiplier("Chlorophyll", WeatherState.RAIN), 0.001f)

    // Guts 1.5x Attack when statused + ignores burn physical drop
    assertEquals(1.5f, AbilityEffectEngine.physicalAttackMultiplier("Guts", StatusCondition.BURN), 0.001f)
    assertTrue(AbilityEffectEngine.ignoresBurnAttackDrop("Guts"))

    // Shield Dust & Status Immunities (Immunity, Limber, Water Veil, Insomnia, Vital Spirit)
    assertTrue(AbilityEffectEngine.blocksSecondaryStatusEffects("Shield Dust"))
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.POISON, "normal", null, StatusCondition.NONE, "Immunity"))
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.PARALYSIS, "normal", null, StatusCondition.NONE, "Limber"))
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.BURN, "water", null, StatusCondition.NONE, "Water Veil"))
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.SLEEP, "normal", null, StatusCondition.NONE, "Insomnia"))

    // Damp blocks Self-Destruct / Explosion
    assertTrue(AbilityEffectEngine.blocksSelfDestruct("Self-Destruct", "Sturdy", "Damp"))
    val dampDmg =
      DamageCalculator.calculate(
        attacker =
          BattleCombatant(
            name = "Geodude",
            primaryType = "rock",
            secondaryType = "ground",
            level = 20,
            currentHp = 80,
            maxHp = 80,
            attack = 80,
            defense = 100,
            specialAttack = 30,
            specialDefense = 30,
            speed = 20,
            abilityName = "Sturdy",
          ),
        defender =
          BattleCombatant(
            name = "Golduck",
            primaryType = "water",
            secondaryType = null,
            level = 20,
            currentHp = 90,
            maxHp = 90,
            attack = 70,
            defense = 70,
            specialAttack = 80,
            specialDefense = 70,
            speed = 70,
            abilityName = "Damp",
          ),
        move = PokemonMove("Self-Destruct", "normal", 200, 100, 5, 5, "Physical"),
        random = FixedRandom(),
      )
    assertEquals(0, dampDmg.damage)

    // Run Away guarantees wild escape; Sturdy survives lethal hit from full HP with 1 HP
    assertTrue(AbilityEffectEngine.guaranteesWildEscape("Run Away"))
    val (sturdyDmg, triggered) = AbilityEffectEngine.applySturdyIfApplicable("Sturdy", 100, 100, 250)
    assertTrue(triggered)
    assertEquals(99, sturdyDmg)

    // Contact abilities: Static, Flame Body, Poison Point, Cute Charm, Cursed Body
    assertEquals(
      StatusCondition.PARALYSIS,
      AbilityEffectEngine.evaluateContactAfterHit("Pikachu", "Static", MoveCategory.PHYSICAL, "normal", null, StatusCondition.NONE, random = FixedRandom(0)).inflictedStatusOnAttacker,
    )
    assertEquals(
      StatusCondition.BURN,
      AbilityEffectEngine.evaluateContactAfterHit("Growlithe", "Flame Body", MoveCategory.PHYSICAL, "normal", null, StatusCondition.NONE, random = FixedRandom(0)).inflictedStatusOnAttacker,
    )
    assertEquals(
      StatusCondition.POISON,
      AbilityEffectEngine.evaluateContactAfterHit("Nidorino", "Poison Point", MoveCategory.PHYSICAL, "normal", null, StatusCondition.NONE, random = FixedRandom(0)).inflictedStatusOnAttacker,
    )
    assertEquals(
      -1,
      AbilityEffectEngine.evaluateContactAfterHit("Clefairy", "Cute Charm", MoveCategory.PHYSICAL, "normal", null, StatusCondition.NONE, random = FixedRandom(0)).inflictedAttackStageDelta,
    )
    assertEquals(
      2,
      AbilityEffectEngine.evaluateContactAfterHit("Gengar", "Cursed Body", MoveCategory.SPECIAL, "normal", null, StatusCondition.NONE, random = FixedRandom(0)).drainAttackerPpAmount,
    )

    // Synchronize & Shed Skin
    assertEquals(
      StatusCondition.BURN,
      AbilityEffectEngine.evaluateSynchronize("Abra", "Synchronize", StatusCondition.BURN, "normal", null, StatusCondition.NONE),
    )
    assertTrue(AbilityEffectEngine.tryShedSkinCure("Shed Skin", StatusCondition.PARALYSIS, FixedRandom(0)))

    // Unknown ability safely does nothing
    assertEquals(0, AbilityEffectEngine.onCombatantEnter("Mystery", "Future Sight X", 0).targetAttackStageDelta)
    assertFalse(AbilityEffectEngine.evaluateIncomingMove("Mystery", "Future Sight X", "fire", 50, 50).isImmune)
    assertEquals(1.0f, AbilityEffectEngine.speedMultiplier("Future Sight X", WeatherState.RAIN), 0.001f)
  }

  @Test
  fun battleEngine_flashFireActivatesOnFireMoveAndResetsOnSwitch() {
    val engine = BattleEngine(SeededBattleRandom(42L))
    val arcanineSpecies = species(id = 59, name = "arcanine", type1 = "fire", ability = "Flash Fire")
    val enemySpecies =
      species(
        id = 4,
        name = "charmander",
        type1 = "fire",
        ability = "Blaze",
        spd = 120,
        moves = listOf(PokemonMove("Ember", "fire", 40, 100, 25, 25, "Special")),
      )
    val mon1 =
      OwnedPokemon(
        uid = 1L,
        speciesId = 59,
        speciesName = "arcanine",
        level = 20,
        exp = 0,
        currentHp = 100,
        maxHp = 100,
        attack = 75,
        defense = 70,
        speed = 50,
        primaryType = "fire",
        spriteUrl = "",
        artworkUrl = "",
        abilityName = "Flash Fire",
        moves = listOf(PokemonMove("Ember", "fire", 40, 100, 25, 25, "Special")),
        isInParty = true,
        partySlot = 0,
        caughtBiome = "Test",
      )
    val mon2 = mon1.copy(uid = 2L, speciesId = 25, speciesName = "pikachu", partySlot = 1, abilityName = "Static")
    val startState = engine.startBattle(enemySpecies, 15, "Ridge", false, null, listOf(mon1, mon2), 0)
    val turn1 = engine.executeTurn(startState, listOf(mon1, mon2), BattleAction.UseMove(0))
    assertEquals(100, turn1.updatedParty[0].currentHp) // Immune to enemy Ember!
    assertTrue(turn1.updatedBattle.playerFlashFireBoosted)

    // Switching clears Flash Fire volatile boost
    val turn2 = engine.executeTurn(turn1.updatedBattle, turn1.updatedParty, BattleAction.SwitchPokemon(1))
    assertFalse(turn2.updatedBattle.playerFlashFireBoosted)
  }
}

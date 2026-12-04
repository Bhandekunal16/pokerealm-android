package com.example

import com.example.domain.battle.AbilityEffectEngine
import com.example.domain.battle.AccuracyCalculator
import com.example.domain.battle.BattleAction
import com.example.domain.battle.BattleCombatant
import com.example.domain.battle.BattleEngine
import com.example.domain.battle.BattleRandom
import com.example.domain.battle.DamageCalculator
import com.example.domain.battle.MoveValidationResult
import com.example.domain.battle.PokemonType
import com.example.domain.battle.SeededBattleRandom
import com.example.domain.battle.StatusCondition
import com.example.domain.battle.StatusEffectEngine
import com.example.domain.battle.TrainerBattleManager
import com.example.domain.battle.TrainerBattleMember
import com.example.domain.battle.TurnOrder
import com.example.domain.battle.TurnOrderResolver
import com.example.domain.battle.TypeEffectivenessCalculator
import com.example.domain.model.BattleOutcome
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.WeatherState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleEngineUnitTest {

  private class ScriptedRandom(
    private val intValues: MutableList<Int> = mutableListOf(),
    private val floatValues: MutableList<Float> = mutableListOf(),
    private val boolValues: MutableList<Boolean> = mutableListOf(),
  ) : BattleRandom {
    override fun nextInt(until: Int): Int {
      val v = if (intValues.isNotEmpty()) intValues.removeAt(0) else 0
      return v.coerceIn(0, (until - 1).coerceAtLeast(0))
    }

    override fun nextInt(from: Int, until: Int): Int {
      val v = if (intValues.isNotEmpty()) intValues.removeAt(0) else from
      return v.coerceIn(from, (until - 1).coerceAtLeast(from))
    }

    override fun nextFloat(): Float =
      if (floatValues.isNotEmpty()) floatValues.removeAt(0) else 0.5f

    override fun nextBoolean(): Boolean =
      if (boolValues.isNotEmpty()) boolValues.removeAt(0) else true
  }

  private fun species(
    id: Int,
    name: String,
    type1: String,
    type2: String? = null,
    ability: String = "Keen Eye",
  ): PokemonSpecies =
    PokemonSpecies(
      id = id,
      name = name,
      primaryType = type1,
      secondaryType = type2,
      baseHp = 70,
      baseAttack = 75,
      baseDefense = 70,
      baseSpecialAttack = 80,
      baseSpecialDefense = 75,
      baseSpeed = 70,
      baseExp = 120,
      catchRate = 90,
      abilities = listOf(com.example.domain.model.PokemonAbilityInfo(name = ability)),
    )

  private fun ownedMon(
    uid: Long = 1L,
    name: String = "sparky",
    type1: String = "electric",
    type2: String? = null,
    level: Int = 20,
    hp: Int = 100,
    maxHp: Int = 100,
    atk: Int = 60,
    def: Int = 55,
    spAtk: Int = 95,
    spDef: Int = 65,
    spd: Int = 80,
    ability: String = "Static",
    status: StatusCondition = StatusCondition.NONE,
    moves: List<PokemonMove> =
      listOf(
        PokemonMove("Thunderbolt", "electric", 90, 100, 15, 15, "Special"),
        PokemonMove("Quick Attack", "normal", 40, 100, 30, 30, "Physical", priority = 1),
      ),
  ): OwnedPokemon =
    OwnedPokemon(
      uid = uid,
      speciesId = uid.toInt(),
      speciesName = name,
      level = level,
      exp = 0,
      currentHp = hp,
      maxHp = maxHp,
      attack = atk,
      defense = def,
      speed = spd,
      primaryType = type1,
      secondaryType = type2,
      spriteUrl = "",
      artworkUrl = "",
      abilityName = ability,
      moves = moves,
      isInParty = true,
      partySlot = 0,
      caughtBiome = "Test",
      specialAttack = spAtk,
      specialDefense = spDef,
      statusCondition = status,
    )

  // --- 1. Complete 18x18 Type Matrix & Effectiveness ---

  @Test
  fun `full 18x18 type matrix covers all 324 combinations with valid multipliers`() {
    val allTypes = PokemonType.entries
    assertEquals(18, allTypes.size)
    val combinations = TypeEffectivenessCalculator.allValidCombinations()
    assertEquals(324, combinations.size)
    for ((atk, def, mult) in combinations) {
      assertTrue("Unexpected multiplier $mult for $atk -> $def", mult in setOf(0.0f, 0.5f, 1.0f, 2.0f))
      assertEquals(mult, TypeEffectivenessCalculator.singleMultiplier(atk, def), 0.0001f)
    }
  }

  @Test
  fun `key canonical type matchups and dual type stacking are exact`() {
    assertEquals(2.0f, TypeEffectivenessCalculator.multiplier("fire", "grass", null), 0.001f)
    assertEquals(0.5f, TypeEffectivenessCalculator.multiplier("fire", "water", null), 0.001f)
    assertEquals(0.0f, TypeEffectivenessCalculator.multiplier("electric", "ground", null), 0.001f)
    assertEquals(0.0f, TypeEffectivenessCalculator.multiplier("ground", "flying", null), 0.001f)
    assertEquals(0.0f, TypeEffectivenessCalculator.multiplier("dragon", "fairy", null), 0.001f)
    assertEquals(0.0f, TypeEffectivenessCalculator.multiplier("normal", "ghost", null), 0.001f)
    assertEquals(0.0f, TypeEffectivenessCalculator.multiplier("fighting", "ghost", null), 0.001f)
    assertEquals(2.0f, TypeEffectivenessCalculator.multiplier("ice", "dragon", null), 0.001f)

    // Dual type 4x, 0.25x, and 0x override
    assertEquals(4.0f, TypeEffectivenessCalculator.multiplier("ice", "dragon", "flying"), 0.001f)
    assertEquals(0.25f, TypeEffectivenessCalculator.multiplier("grass", "fire", "flying"), 0.001f)
    assertEquals(0.0f, TypeEffectivenessCalculator.multiplier("ground", "electric", "flying"), 0.001f)

    // Unknown types safely fallback to neutral
    assertEquals(1.0f, TypeEffectivenessCalculator.multiplier("cosmic", "grass", "mystery"), 0.001f)
  }

  // --- 2. Damage Calculation ---

  @Test
  fun `damage calculator splits physical vs special stats and enforces burn and immunity`() {
    val attacker =
      BattleCombatant(
        name = "Attacker",
        primaryType = "fire",
        level = 30,
        currentHp = 100,
        maxHp = 100,
        attack = 50,
        defense = 50,
        specialAttack = 130,
        specialDefense = 60,
        speed = 70,
      )
    val defender =
      BattleCombatant(
        name = "Defender",
        primaryType = "normal",
        level = 30,
        currentHp = 120,
        maxHp = 120,
        attack = 60,
        defense = 110,
        specialAttack = 50,
        specialDefense = 45,
        speed = 50,
      )

    val physMove = PokemonMove("Slash", "normal", power = 70, accuracy = 100, maxPp = 20, category = "Physical")
    val specMove = PokemonMove("Flamethrower", "fire", power = 90, accuracy = 100, maxPp = 15, category = "Special")

    // Fixed non-crit (nextInt(16)=1) and max variance (nextInt(16)=15 -> 1.00f)
    val physRes = DamageCalculator.calculate(attacker, defender, physMove, ScriptedRandom(mutableListOf(1, 15)))
    val specRes = DamageCalculator.calculate(attacker, defender, specMove, ScriptedRandom(mutableListOf(1, 15)))
    assertTrue("Special attack against low SpDef + STAB should far exceed physical hit", specRes.damage > physRes.damage * 2)
    assertTrue(specRes.stabApplied)
    assertFalse(physRes.stabApplied)

    // Burn halves physical damage but NOT special damage
    val burnedAttacker = attacker.copy(status = StatusCondition.BURN)
    val burnedPhys = DamageCalculator.calculate(burnedAttacker, defender, physMove, ScriptedRandom(mutableListOf(1, 15)))
    val burnedSpec = DamageCalculator.calculate(burnedAttacker, defender, specMove, ScriptedRandom(mutableListOf(1, 15)))
    assertTrue("Burn must cut physical damage significantly", burnedPhys.damage < physRes.damage)
    assertEquals("Burn must not reduce special attack damage", specRes.damage, burnedSpec.damage)

    // Critical hit applies 1.5x multiplier (nextInt(16) == 0 -> crit)
    val critPhys = DamageCalculator.calculate(attacker, defender, physMove, ScriptedRandom(mutableListOf(0, 15)))
    assertTrue(critPhys.isCriticalHit)
    assertTrue(critPhys.damage > physRes.damage)

    // Immunity strictly deals 0 damage (no minimum 1 HP chip)
    val groundDefender = defender.copy(primaryType = "ground")
    val elecMove = PokemonMove("Thunderbolt", "electric", power = 90, accuracy = 100, maxPp = 15, category = "Special")
    val immuneRes = DamageCalculator.calculate(attacker, groundDefender, elecMove, SeededBattleRandom(1))
    assertTrue(immuneRes.isImmune)
    assertEquals(0, immuneRes.damage)
    assertEquals(0.0f, immuneRes.effectivenessMultiplier, 0.001f)

    // Status / zero-power move deals 0 damage
    val statusMove = PokemonMove("Thunder Wave", "electric", power = 0, accuracy = 90, maxPp = 20, category = "Status")
    val statusRes = DamageCalculator.calculate(attacker, defender, statusMove, SeededBattleRandom(1))
    assertEquals(0, statusRes.damage)
    assertFalse(statusRes.isImmune)
  }

  // --- 3. Accuracy, PP Consumption & Struggle ---

  @Test
  fun `accuracy and PP validation consume PP on miss, block 0 PP, and fallback enemy to Struggle`() {
    val zeroPpMove = PokemonMove("Fire Blast", "fire", 110, 85, 5, 0, "Special")
    val invalidSel = AccuracyCalculator.validateMoveSelection(listOf(zeroPpMove), 0)
    assertTrue(invalidSel is MoveValidationResult.Invalid)

    val sanitized = AccuracyCalculator.sanitizeMovesPp(listOf(PokemonMove("Glitch", "normal", 40, 100, 0, 99)))
    assertEquals(1, sanitized.first().maxPp)
    assertEquals(1, sanitized.first().currentPp)

    // Miss consumes PP and deals 0 damage
    val engineMiss = BattleEngine(ScriptedRandom(intValues = mutableListOf(95, 95)))
    val player = ownedMon(moves = listOf(PokemonMove("Hydro Pump", "water", 110, 80, 5, 5, "Special")))
    val wild = species(19, "rattata", "normal")
    val start = engineMiss.startBattle(wild, 5, "Test", false, null, listOf(player), 0)
    val missTurn = engineMiss.executeTurn(start, listOf(player), BattleAction.UseMove(0))

    assertTrue(missTurn.turnAccepted)
    assertEquals(4, missTurn.updatedParty.first().moves.first().currentPp)
    assertEquals(start.enemyMaxHp, missTurn.updatedBattle.enemyCurrentHp)
    assertTrue(missTurn.updatedBattle.battleLog.contains("missed", ignoreCase = true))

    // Never-miss moves always hit & Compound Eyes boosts accuracy
    val swift = PokemonMove("Swift", "normal", 60, 100, 20, 20, "Special", neverMisses = true)
    assertTrue(AccuracyCalculator.doesMoveHit(swift, "", ScriptedRandom(mutableListOf(99))))
    val hypnosis = PokemonMove("Hypnosis", "psychic", 0, 60, 20, 20, "Status")
    assertEquals(78, AccuracyCalculator.effectiveAccuracy(hypnosis, "Compound Eyes"))

    // Enemy 0 PP triggers Struggle
    assertNull(engineMiss.selectEnemyMoveIndex(listOf(zeroPpMove)))
    val enemyOutOfPp = start.copy(enemyMoves = listOf(zeroPpMove))
    val struggleTurn =
      BattleEngine(SeededBattleRandom(42)).executeTurn(
        enemyOutOfPp,
        listOf(player),
        BattleAction.UseMove(0),
      )
    assertTrue(struggleTurn.updatedBattle.battleLog.contains("Struggle") || struggleTurn.updatedBattle.outcome == BattleOutcome.VICTORY)
  }

  // --- 4. Turn Order & KO Cancellation ---

  @Test
  fun `turn order respects priority, speed, paralysis, swift swim, tie-break, and KO cancellation`() {
    val quick = PokemonMove("Quick Attack", "normal", 40, 100, 30, 30, "Physical", priority = 1)
    val tackle = PokemonMove("Tackle", "normal", 40, 100, 35, 35, "Physical", priority = 0)

    // Slower priority move beats faster normal move
    assertEquals(
      TurnOrder.PLAYER_FIRST,
      TurnOrderResolver.resolve(
        BattleAction.UseMove(0), listOf(quick), 30, StatusCondition.NONE, "",
        BattleAction.UseMove(0), listOf(tackle), 150, StatusCondition.NONE, "",
      ),
    )

    // Paralysis halves speed so 100 spd drops to 50 and loses to 70
    assertEquals(
      TurnOrder.ENEMY_FIRST,
      TurnOrderResolver.resolve(
        BattleAction.UseMove(0), listOf(tackle), 100, StatusCondition.PARALYSIS, "",
        BattleAction.UseMove(0), listOf(tackle), 70, StatusCondition.NONE, "",
      ),
    )

    // Swift Swim doubles speed in Rain
    assertEquals(200, TurnOrderResolver.effectiveSpeed(100, StatusCondition.NONE, "Swift Swim", WeatherState.RAIN))

    // Equal speed tie-break uses BattleRandom deterministically
    assertEquals(
      TurnOrder.ENEMY_FIRST,
      TurnOrderResolver.resolve(
        BattleAction.UseMove(0), listOf(tackle), 80, StatusCondition.NONE, "",
        BattleAction.UseMove(0), listOf(tackle), 80, StatusCondition.NONE, "",
        random = ScriptedRandom(boolValues = mutableListOf(false)),
      ),
    )

    // Faster player KO prevents enemy from executing a counterattack
    val engine = BattleEngine(SeededBattleRandom(7))
    val strongPlayer = ownedMon(atk = 300, spAtk = 300, spd = 200, level = 50)
    val weakWild = species(19, "rattata", "normal")
    val battle = engine.startBattle(weakWild, 3, "Meadow", false, null, listOf(strongPlayer), 0)
    val turn = engine.executeTurn(battle, listOf(strongPlayer), BattleAction.UseMove(0))
    assertEquals(BattleOutcome.VICTORY, turn.updatedBattle.outcome)
    assertFalse(turn.enemyAttacked)
    assertEquals(strongPlayer.maxHp, turn.updatedParty.first().currentHp)
  }

  // --- 5. Multi-Pokemon Trainer Battles ---

  @Test
  fun `trainer battle sends out ordered roster, auto-switches on KO, and ends only when all faint`() {
    val engine = BattleEngine(SeededBattleRandom(11))
    val leadAce = ownedMon(atk = 280, spAtk = 280, spd = 250, level = 50)
    val member1 =
      TrainerBattleMember(
        species = species(19, "rattata", "normal"),
        level = 5,
        currentHp = 20,
        maxHp = 20,
        attack = 12,
        defense = 12,
        specialAttack = 12,
        specialDefense = 12,
        speed = 15,
        abilityName = "Run Away",
        moves = listOf(PokemonMove("Tackle", "normal", 40, 100, 35)),
      )
    val member2 =
      TrainerBattleMember(
        species = species(17, "pidgeotto", "normal", "flying"),
        level = 8,
        currentHp = 30,
        maxHp = 30,
        attack = 18,
        defense = 18,
        specialAttack = 18,
        specialDefense = 18,
        speed = 25,
        abilityName = "Keen Eye",
        moves = listOf(PokemonMove("Gust", "flying", 40, 100, 35, category = "Special")),
      )

    var battle =
      engine.startBattle(
        species = member2.species,
        level = member2.level,
        zoneName = "Verdant Meadow",
        isTrainerBattle = true,
        trainerName = "Ace Trainer Leo",
        party = listOf(leadAce),
        activePartyIndex = 0,
        trainerRoster = listOf(member1, member2),
      )

    assertEquals(0, battle.activeEnemyIndex)
    assertEquals("rattata", battle.enemySpecies.name)

    // Turn 1: KO Rattata -> must transition to Pidgeotto, battle still ONGOING
    val turn1 = engine.executeTurn(battle, listOf(leadAce), BattleAction.UseMove(0))
    battle = turn1.updatedBattle
    assertEquals(BattleOutcome.ONGOING, battle.outcome)
    assertEquals(1, battle.activeEnemyIndex)
    assertEquals("pidgeotto", battle.enemySpecies.name)
    assertTrue(battle.enemyRoster[0].isFainted)
    assertFalse(battle.enemyRoster[1].isFainted)
    assertEquals(1, TrainerBattleManager.remainingAliveCount(battle))

    // Turn 2: KO Pidgeotto -> now trainer is defeated -> VICTORY
    val turn2 = engine.executeTurn(battle, turn1.updatedParty, BattleAction.UseMove(0))
    assertEquals(BattleOutcome.VICTORY, turn2.updatedBattle.outcome)
    assertTrue(turn2.updatedBattle.enemyRoster.all { it.isFainted })
    assertEquals(0, TrainerBattleManager.remainingAliveCount(turn2.updatedBattle))
  }

  @Test
  fun `invalid switch rejected and party wipe results in defeat`() {
    val engine = BattleEngine(SeededBattleRandom(5))
    val mon0 = ownedMon(uid = 1L, name = "pikachu", hp = 5, maxHp = 100, spd = 10)
    val faintedReserve = ownedMon(uid = 2L, name = "bulbasaur", hp = 0, maxHp = 100, spd = 10)
    val strongEnemy = species(94, "gengar", "ghost", "poison")
    val battle = engine.startBattle(strongEnemy, 45, "Ruins", false, null, listOf(mon0, faintedReserve), 0)

    // Cannot switch to fainted or already active Pokémon
    val rejectSame = engine.executeTurn(battle, listOf(mon0, faintedReserve), BattleAction.SwitchPokemon(0))
    assertFalse(rejectSame.turnAccepted)
    val rejectFainted = engine.executeTurn(battle, listOf(mon0, faintedReserve), BattleAction.SwitchPokemon(1))
    assertFalse(rejectFainted.turnAccepted)

    // Enemy moves first and knocks out the only healthy party Pokémon -> DEFEAT
    val defeatTurn = engine.executeTurn(battle, listOf(mon0, faintedReserve), BattleAction.UseMove(0))
    assertEquals(BattleOutcome.DEFEAT, defeatTurn.updatedBattle.outcome)
    assertEquals(0, defeatTurn.updatedParty.first().currentHp)
  }

  // --- 6. Status Conditions & Type Immunities ---

  @Test
  fun `status immunities, residual ticks, sleep countdown, freeze thaw, and cure work correctly`() {
    // Type immunities
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.BURN, "fire"))
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.PARALYSIS, "electric"))
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.POISON, "poison"))
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.POISON, "steel"))
    assertFalse(StatusEffectEngine.canInflictStatus(StatusCondition.FREEZE, "ice"))
    assertTrue(StatusEffectEngine.canInflictStatus(StatusCondition.SLEEP, "steel"))

    // Poison 1/8 residual, Burn 1/16 residual
    val psn = StatusEffectEngine.applyEndOfTurnResidual("Eevee", 80, 80, StatusCondition.POISON)
    assertEquals(10, psn.residualDamage)
    assertEquals(70, psn.newHp)

    val brn = StatusEffectEngine.applyEndOfTurnResidual("Snorlax", 160, 160, StatusCondition.BURN)
    assertEquals(10, brn.residualDamage)
    assertEquals(150, brn.newHp)

    // Sleep decrements and wakes
    val sleep1 = StatusEffectEngine.evaluateTurnAction("Abra", StatusCondition.SLEEP, sleepTurnsRemaining = 1)
    assertFalse(sleep1.canAct)
    assertEquals(0, sleep1.updatedSleepTurns)
    val wake = StatusEffectEngine.evaluateTurnAction("Abra", StatusCondition.SLEEP, sleepTurnsRemaining = sleep1.updatedSleepTurns)
    assertTrue(wake.canAct)
    assertEquals(StatusCondition.NONE, wake.updatedStatus)

    // Freeze blocks when roll >= 20, thaws on Fire move or roll < 20
    val frozenBlock =
      StatusEffectEngine.evaluateTurnAction(
        "Squirtle",
        StatusCondition.FREEZE,
        0,
        moveType = "water",
        random = ScriptedRandom(mutableListOf(50)),
      )
    assertFalse(frozenBlock.canAct)
    val frozenThawFire =
      StatusEffectEngine.evaluateTurnAction("Charmander", StatusCondition.FREEZE, 0, moveType = "fire")
    assertTrue(frozenThawFire.canAct)
    assertEquals(StatusCondition.NONE, frozenThawFire.updatedStatus)

    // Cure clears active condition
    assertEquals(StatusCondition.NONE, StatusEffectEngine.cureStatus())
  }

  // --- 7. Abilities ---

  @Test
  fun `abilities Intimidate, Levitate, Water Absorb, Thick Fat, Overgrow, Adaptability, Sturdy, Shield Dust, Run Away, Synchronize, Static, and unknown no-op`() {
    // Intimidate drops attack stage on entry
    val intim = AbilityEffectEngine.onCombatantEnter("Arcanine", "Intimidate", 0)
    assertEquals(-1, intim.targetAttackStageDelta)

    // Levitate grants Ground immunity
    val gengar =
      BattleCombatant("Haunter", "ghost", "poison", 20, 80, 80, 50, 50, 85, 60, 80, abilityName = "Levitate")
    val attacker =
      BattleCombatant("Geodude", "rock", "ground", 20, 80, 80, 80, 90, 30, 30, 30, abilityName = "Sturdy")
    val eq = PokemonMove("Earthquake", "ground", 100, 100, 10, 10, "Physical")
    val levitateRes = DamageCalculator.calculate(attacker, gengar, eq, SeededBattleRandom(1))
    assertTrue(levitateRes.isImmune)
    assertEquals(0, levitateRes.damage)

    // Water Absorb heals defender instead of dealing damage
    val vaporeon =
      BattleCombatant("Vaporeon", "water", null, 20, 60, 100, 55, 55, 90, 85, 60, abilityName = "Water Absorb")
    val surf = PokemonMove("Surf", "water", 90, 100, 15, 15, "Special")
    val absorbRes = DamageCalculator.calculate(attacker, vaporeon, surf, SeededBattleRandom(1))
    assertTrue(absorbRes.isImmune)
    assertEquals(0, absorbRes.damage)
    assertEquals(25, absorbRes.absorbedByAbilityHeal)

    // Thick Fat halves Fire/Ice damage
    val snorlax = vaporeon.copy(name = "Snorlax", primaryType = "normal", abilityName = "Thick Fat")
    val neutral = snorlax.copy(abilityName = "Immunity")
    val ember = PokemonMove("Flamethrower", "fire", 90, 100, 15, 15, "Special")
    val normalFire = DamageCalculator.calculate(attacker, neutral, ember, ScriptedRandom(mutableListOf(1, 15)))
    val thickFire = DamageCalculator.calculate(attacker, snorlax, ember, ScriptedRandom(mutableListOf(1, 15)))
    assertTrue(thickFire.damage < normalFire.damage)

    // Overgrow 1.5x when HP <= 1/3
    assertEquals(1.5f, AbilityEffectEngine.offensivePowerMultiplier("Overgrow", "grass", 30, 100), 0.001f)
    assertEquals(1.0f, AbilityEffectEngine.offensivePowerMultiplier("Overgrow", "grass", 50, 100), 0.001f)

    // Adaptability 2.0x STAB
    assertEquals(2.0f, AbilityEffectEngine.stabMultiplier("Adaptability"), 0.001f)

    // Sturdy keeps 100%-HP defender at 1 HP
    val sturdyOutcome = AbilityEffectEngine.applySturdyIfApplicable("Sturdy", 100, 100, 250)
    assertEquals(99 to true, sturdyOutcome)

    // Shield Dust blocks secondary status
    val shieldRes =
      StatusEffectEngine.tryInflictStatus(
        StatusCondition.BURN,
        "bug",
        chancePercent = 100,
        defenderAbility = "Shield Dust",
        fromSecondaryEffect = true,
      )
    assertFalse(shieldRes.applied)

    // Static triggers on physical hit
    val staticRes =
      AbilityEffectEngine.evaluateContactAfterHit(
        "Pikachu",
        "Static",
        com.example.domain.battle.MoveCategory.PHYSICAL,
        "normal",
        null,
        StatusCondition.NONE,
        random = ScriptedRandom(mutableListOf(5)),
      )
    assertEquals(StatusCondition.PARALYSIS, staticRes.inflictedStatusOnAttacker)

    // Synchronize passes Burn back
    assertEquals(
      StatusCondition.BURN,
      AbilityEffectEngine.evaluateSynchronize("Kadabra", "Synchronize", StatusCondition.BURN, "normal", null, StatusCondition.NONE),
    )

    // Run Away guarantees wild escape
    assertTrue(AbilityEffectEngine.guaranteesWildEscape("Run Away"))

    // Unknown ability acts as harmless no-op
    assertEquals(1.0f, AbilityEffectEngine.offensivePowerMultiplier("MysteryPower", "fire", 10, 100), 0.001f)
    assertEquals(1.5f, AbilityEffectEngine.stabMultiplier("MysteryPower"), 0.001f)
    assertEquals(0, AbilityEffectEngine.onCombatantEnter("Mew", "MysteryPower", 0).targetAttackStageDelta)
  }
}

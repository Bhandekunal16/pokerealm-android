package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.OwnedPokemonEntity
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.remote.PokemonApiService
import com.example.data.repository.GameRepository
import com.example.domain.battle.BattleAction
import com.example.domain.battle.BattleAiDifficulty
import com.example.domain.battle.BattleCombatant
import com.example.domain.battle.BattleEngine
import com.example.domain.battle.BattleRandom
import com.example.domain.battle.BattleRulesConfig
import com.example.domain.battle.DamageCalculator
import com.example.domain.battle.StatusCondition
import com.example.domain.battle.TrainerBattleMember
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.usecase.CalculateBattleRewardsUseCase
import com.example.domain.usecase.CalculateDamageUseCase
import com.example.domain.usecase.EndBattleUseCase
import com.example.domain.usecase.ExecuteBattleTurnUseCase
import com.example.domain.usecase.SelectBattleMoveUseCase
import com.example.domain.usecase.StartBattleUseCase
import com.example.domain.usecase.SwitchBattlePokemonUseCase
import com.example.domain.usecase.UseBattleItemUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TurnBasedBattleSystemTest {

  private class FixedRandom(
    private val ints: List<Int> = emptyList(),
    private val floats: List<Float> = emptyList(),
    private val boolValue: Boolean = true,
  ) : BattleRandom {
    private var iIdx = 0
    private var fIdx = 0

    override fun nextInt(until: Int): Int {
      if (until <= 1) return 0
      val raw = if (ints.isNotEmpty()) ints[iIdx++ % ints.size] else 1
      return raw.coerceIn(0, until - 1)
    }

    override fun nextInt(from: Int, until: Int): Int {
      if (until <= from) return from
      val raw = if (ints.isNotEmpty()) ints[iIdx++ % ints.size] else from
      return raw.coerceIn(from, until - 1)
    }

    override fun nextFloat(): Float =
      if (floats.isNotEmpty()) floats[fIdx++ % floats.size] else 0.5f

    override fun nextBoolean(): Boolean = boolValue
  }

  private fun speciesById(id: Int) = SeedCatalog.initialSpecies.first { it.id == id }

  private fun makeOwned(
    uid: Long = 1L,
    speciesId: Int = 7, // Squirtle
    level: Int = 10,
    hp: Int = 60,
    maxHp: Int = 60,
    speed: Int = 40,
    status: StatusCondition = StatusCondition.NONE,
    moves: List<PokemonMove> =
      listOf(
        PokemonMove("Water Gun", "water", 40, 100, 25, 25, "Special"),
        PokemonMove("Tackle", "normal", 40, 100, 35, 35, "Physical"),
      ),
  ): OwnedPokemon {
    val sp = speciesById(speciesId)
    return PlayablePokemonMapper.toOwnedPokemon(sp, level, inParty = true, slot = (uid - 1).toInt(), biome = "Emerald Forest")
      .copy(
        uid = uid,
        currentHp = hp,
        maxHp = maxHp,
        speed = speed,
        statusCondition = status,
        moves = moves,
      )
  }

  // 1. Basic 1v1 battle
  @Test
  fun `01 basic 1v1 battle exchanges turns and updates both HP bars`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10, 5, 10)))
    val startBattle = StartBattleUseCase(engine)
    val executeTurn = ExecuteBattleTurnUseCase(engine)

    val party = listOf(makeOwned(speciesId = 7, level = 10, hp = 80, maxHp = 80, speed = 50))
    val battle = startBattle(speciesById(1), 8, "Emerald Forest", false, null, party, 0)
      .copy(
        enemyCurrentHp = 80,
        enemyMaxHp = 80,
        enemySpeed = 30,
        enemyMoves = listOf(PokemonMove("Tackle", "normal", 35, 100, 35, 35, "Physical")),
      )

    val turn = executeTurn(battle, party, BattleAction.UseMove(1))
    assertTrue(turn.turnAccepted)
    assertTrue(turn.playerAttacked)
    assertTrue(turn.enemyAttacked)
    assertTrue(turn.updatedBattle.enemyCurrentHp < 80)
    assertTrue(turn.updatedParty.first().currentHp < 80)
    assertEquals(BattleOutcome.ONGOING, turn.updatedBattle.outcome)
    assertTrue(turn.updatedBattle.battleId.isNotBlank())
  }

  // 2. Player wins
  @Test
  fun `02 player wins wild battle when enemy HP drops to zero`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val party = listOf(makeOwned(speciesId = 4, level = 20, hp = 100, maxHp = 100, speed = 90, moves = listOf(
      PokemonMove("Flamethrower", "fire", 90, 100, 15, 15, "Special"),
    )))
    val battle = engine.startBattle(speciesById(1), 5, "Emerald Forest", false, null, party, 0)
      .copy(enemyCurrentHp = 10, enemyMaxHp = 30, enemySpeed = 10)

    val turn = engine.executeTurn(battle, party, BattleAction.UseMove(0))
    assertEquals(BattleOutcome.VICTORY, turn.updatedBattle.outcome)
    assertEquals(0, turn.updatedBattle.enemyCurrentHp)
    assertFalse(turn.enemyAttacked)
  }

  // 3. Player loses
  @Test
  fun `03 player loses battle when all party pokemon faint and HP never goes negative`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val party = listOf(makeOwned(speciesId = 7, level = 5, hp = 3, maxHp = 40, speed = 5))
    val battle = engine.startBattle(speciesById(25), 25, "Emerald Forest", false, null, party, 0)
      .copy(
        enemySpeed = 100,
        enemySpecialAttack = 110,
        enemyMoves = listOf(PokemonMove("Thunderbolt", "electric", 90, 100, 15, 15, "Special")),
      )

    val turn = engine.executeTurn(battle, party, BattleAction.UseMove(0))
    assertEquals(BattleOutcome.DEFEAT, turn.updatedBattle.outcome)
    assertEquals(0, turn.updatedParty.first().currentHp)
    assertTrue(turn.updatedParty.first().isFainted)
  }

  // 4. Wild Pokémon faints
  @Test
  fun `04 wild pokemon faints stops its action and logs faint message`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val party = listOf(makeOwned(speciesId = 25, level = 25, speed = 95, moves = listOf(
      PokemonMove("Thunderbolt", "electric", 90, 100, 15, 15, "Special"),
    )))
    val battle = engine.startBattle(speciesById(7), 5, "Sapphire Coast", false, null, party, 0)
      .copy(enemyCurrentHp = 5, enemySpeed = 10)

    val turn = engine.executeTurn(battle, party, BattleAction.UseMove(0))
    assertEquals(1, turn.faintedEnemyCount)
    assertFalse(turn.enemyAttacked)
    assertTrue(turn.updatedBattle.battleLog.contains("fainted!", ignoreCase = true))
  }

  // 5. Player Pokémon faints -> forced manual replacement selection
  @Test
  fun `05 player pokemon faint triggers forced replacement choice without free enemy hit`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val switchUseCase = SwitchBattlePokemonUseCase(engine)
    val party = listOf(
      makeOwned(uid = 1L, speciesId = 7, level = 5, hp = 2, maxHp = 40, speed = 5),
      makeOwned(uid = 2L, speciesId = 4, level = 12, hp = 60, maxHp = 60, speed = 45),
    )
    val battle = engine.startBattle(speciesById(25), 20, "Emerald Forest", false, null, party, 0)
      .copy(
        enemySpeed = 99,
        enemySpecialAttack = 90,
        enemyMoves = listOf(PokemonMove("Thunderbolt", "electric", 90, 100, 15, 15, "Special")),
      )

    val koTurn = engine.executeTurn(battle, party, BattleAction.UseMove(0), requireManualFaintSwitch = true)
    assertTrue(koTurn.updatedBattle.requiresForcedSwitch)
    assertEquals(BattleSubMenu.PARTY, koTurn.updatedBattle.subMenu)
    assertEquals(0, koTurn.updatedParty[0].currentHp)

    // Cannot attack while forced switch is pending
    val blockedMove = engine.executeTurn(koTurn.updatedBattle, koTurn.updatedParty, BattleAction.UseMove(0), requireManualFaintSwitch = true)
    assertFalse(blockedMove.turnAccepted)

    // Selecting healthy replacement succeeds cleanly without opponent getting an extra free turn
    val switchResult = switchUseCase(koTurn.updatedBattle, koTurn.updatedParty, 1)
    assertTrue(switchResult.turnAccepted)
    assertFalse(switchResult.updatedBattle.requiresForcedSwitch)
    assertEquals(1, switchResult.updatedBattle.activePartyIndex)
    assertEquals(60, switchResult.updatedParty[1].currentHp)
  }

  // 6. Switching Pokémon voluntarily consumes turn
  @Test
  fun `06 voluntary switch updates active index and lets opponent attack`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val party = listOf(
      makeOwned(uid = 1L, speciesId = 7, level = 10, hp = 60, maxHp = 60),
      makeOwned(uid = 2L, speciesId = 1, level = 10, hp = 65, maxHp = 65),
    )
    val battle = engine.startBattle(speciesById(4), 10, "Emerald Forest", false, null, party, 0)
      .copy(enemyMoves = listOf(PokemonMove("Tackle", "normal", 35, 100, 35, 35, "Physical")))

    val result = SwitchBattlePokemonUseCase(engine)(battle, party, 1)
    assertTrue(result.turnAccepted)
    assertEquals(1, result.updatedBattle.activePartyIndex)
    assertTrue(result.enemyAttacked)
    assertTrue(result.updatedParty[1].currentHp < 65)
  }

  // 7. Switching to fainted or active Pokémon is prevented
  @Test
  fun `07 switching to fainted or already active pokemon is rejected`() {
    val engine = BattleEngine()
    val party = listOf(
      makeOwned(uid = 1L, speciesId = 7, hp = 50, maxHp = 50),
      makeOwned(uid = 2L, speciesId = 4, hp = 0, maxHp = 50),
    )
    val battle = engine.startBattle(speciesById(1), 5, "Emerald Forest", false, null, party, 0)

    val faintedSwitch = engine.executeTurn(battle, party, BattleAction.SwitchPokemon(1))
    assertFalse(faintedSwitch.turnAccepted)

    val sameSwitch = engine.executeTurn(battle, party, BattleAction.SwitchPokemon(0))
    assertFalse(sameSwitch.turnAccepted)
  }

  // 8. Type effectiveness (super, resist, immunity)
  @Test
  fun `08 type effectiveness handles super effective, not very effective, and immunity message`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val calc = CalculateDamageUseCase(random = FixedRandom(ints = listOf(5, 10)))
    val fireAtk = BattleCombatant("Charmander", "fire", null, 15, 60, 60, 60, 50, 70, 50, 60)
    val grassDef = BattleCombatant("Bulbasaur", "grass", null, 15, 60, 60, 50, 50, 60, 50, 45)
    val waterDef = BattleCombatant("Squirtle", "water", null, 15, 60, 60, 50, 60, 50, 60, 45)
    val ember = PokemonMove("Ember", "fire", 40, 100, 25, 25, "Special")

    val superRes = calc(fireAtk, grassDef, ember)
    val resistRes = calc(fireAtk, waterDef, ember)
    assertEquals(2.0f, superRes.effectivenessMultiplier)
    assertEquals(0.5f, resistRes.effectivenessMultiplier)
    assertTrue(superRes.damage > resistRes.damage * 2)

    // Ground vs Electric immunity -> "It had no effect!"
    val party = listOf(makeOwned(speciesId = 25, level = 10, speed = 80, moves = listOf(
      PokemonMove("Thunder Shock", "electric", 40, 100, 30, 30, "Special"),
    )))
    val geodude = speciesById(74) // Rock/Ground
    val battle = engine.startBattle(geodude, 10, "Ember Ridge", false, null, party, 0)
      .copy(enemyCurrentHp = 60, enemyMaxHp = 60, enemySpeed = 10)
    val turn = engine.executeTurn(battle, party, BattleAction.UseMove(0))
    assertEquals(60, turn.updatedBattle.enemyCurrentHp)
    assertTrue(turn.updatedBattle.battleLog.contains("It had no effect!", ignoreCase = true))
  }

  // 9. STAB calculation
  @Test
  fun `09 stab boosts same type move damage over neutral non-stab move`() {
    val moveWater = PokemonMove("Water Pulse", "water", 60, 100, 20, 20, "Special")
    val moveNormal = PokemonMove("Swift", "normal", 60, 100, 20, 20, "Special")
    val attacker = BattleCombatant("Squirtle", "water", null, 20, 80, 80, 60, 60, 75, 60, 50)
    val defender = BattleCombatant("Rattata", "normal", null, 20, 80, 80, 50, 50, 50, 50, 50)

    val stabHit = DamageCalculator.calculate(attacker, defender, moveWater, FixedRandom(ints = listOf(5, 10)))
    val nonStabHit = DamageCalculator.calculate(attacker, defender, moveNormal, FixedRandom(ints = listOf(5, 10)))
    assertTrue(stabHit.stabApplied)
    assertFalse(nonStabHit.stabApplied)
    assertTrue(stabHit.damage > nonStabHit.damage)
  }

  // 10. Critical hits (configurable rules)
  @Test
  fun `10 critical hit probability and multiplier respect BattleRulesConfig`() {
    val rulesAlwaysCrit = BattleRulesConfig(critDenominator = 1, critMultiplier = 2.0f, minVariancePercent = 100, maxVariancePercent = 100)
    val rulesNeverCrit = BattleRulesConfig(critDenominator = 1000, critMultiplier = 2.0f, minVariancePercent = 100, maxVariancePercent = 100)
    val atk = BattleCombatant("Pikachu", "electric", null, 20, 80, 80, 70, 50, 70, 50, 90)
    val def = BattleCombatant("Pidgey", "normal", null, 20, 80, 80, 50, 50, 50, 50, 50)
    val move = PokemonMove("Quick Attack", "normal", 40, 100, 30, 30, "Physical")

    val crit = DamageCalculator.calculate(atk, def, move, FixedRandom(ints = listOf(0, 0)), rulesAlwaysCrit)
    val normal = DamageCalculator.calculate(atk, def, move, FixedRandom(ints = listOf(5, 0)), rulesNeverCrit)
    assertTrue(crit.isCriticalHit)
    assertFalse(normal.isCriticalHit)
    assertTrue(crit.damage >= (normal.damage * 1.8f).toInt())
  }

  // 11. Move accuracy, PP consumption, and Struggle fallback
  @Test
  fun `11 missed move consumes PP, zero PP is rejected, and Struggle executes when all moves exhausted`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(99, 5, 10))) // 99 causes 50% accuracy move to miss
    val party = listOf(makeOwned(speciesId = 4, level = 15, hp = 80, maxHp = 80, speed = 80, moves = listOf(
      PokemonMove("Wild Swing", "normal", 70, 50, 10, 10, "Physical"),
    )))
    val battle = engine.startBattle(speciesById(1), 10, "Emerald Forest", false, null, party, 0)
      .copy(enemyCurrentHp = 80, enemyMaxHp = 80, enemySpeed = 10)

    val missTurn = engine.executeTurn(battle, party, BattleAction.UseMove(0))
    assertEquals(9, missTurn.updatedParty.first().moves[0].currentPp)
    assertTrue(missTurn.updatedBattle.battleLog.contains("missed!", ignoreCase = true))

    // All moves 0 PP -> regular slot rejected, Struggle (-1) succeeds with recoil
    val emptyPpParty = listOf(party.first().copy(moves = listOf(party.first().moves[0].copy(currentPp = 0))))
    val rejected = engine.executeTurn(battle, emptyPpParty, BattleAction.UseMove(0))
    assertFalse(rejected.turnAccepted)

    val struggleTurn = engine.executeTurn(battle, emptyPpParty, BattleAction.UseMove(-1))
    assertTrue(struggleTurn.turnAccepted)
    assertTrue(struggleTurn.updatedBattle.battleLog.contains("Struggle", ignoreCase = true))
    assertTrue(struggleTurn.updatedBattle.battleLog.contains("recoil", ignoreCase = true))
  }

  // 12. Status, healing, stat-stage, and recoil moves
  @Test
  fun `12 status, healing, stat stage, and recoil moves apply accurately`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(1, 5, 10)))
    val recover = PokemonMove("Recover", "normal", 0, 100, 10, 10, "Status", neverMisses = true, healPercent = 50)
    val swordsDance = PokemonMove("Swords Dance", "normal", 0, 100, 20, 20, "Status", neverMisses = true, selfAttackStageDelta = 2)
    val takeDown = PokemonMove("Take Down", "normal", 90, 100, 20, 20, "Physical", recoilPercent = 25)
    val thunderWave = PokemonMove("Thunder Wave", "electric", 0, 100, 20, 20, "Status", inflictedStatus = StatusCondition.PARALYSIS, statusChancePercent = 100, neverMisses = true)

    val party = listOf(makeOwned(speciesId = 25, level = 20, hp = 40, maxHp = 100, speed = 90, moves = listOf(recover, swordsDance, takeDown, thunderWave)))
    val passiveEnemy = engine.startBattle(speciesById(7), 10, "Sapphire Coast", false, null, party, 0)
      .copy(
        enemyCurrentHp = 150,
        enemyMaxHp = 150,
        enemySpeed = 5,
        enemyMoves = listOf(PokemonMove("Splash", "normal", 0, 100, 40, 40, "Status")),
      )

    val healRes = engine.executeTurn(passiveEnemy, party, BattleAction.UseMove(0))
    assertEquals(90, healRes.updatedParty.first().currentHp)

    val buffRes = engine.executeTurn(healRes.updatedBattle, healRes.updatedParty, BattleAction.UseMove(1))
    assertEquals(2, buffRes.updatedBattle.playerAttackStage)

    val recoilRes = engine.executeTurn(buffRes.updatedBattle, buffRes.updatedParty, BattleAction.UseMove(2))
    assertTrue(recoilRes.updatedParty.first().currentHp < 90)
    assertTrue(recoilRes.updatedBattle.battleLog.contains("recoil", ignoreCase = true))

    val statusRes = engine.executeTurn(recoilRes.updatedBattle, recoilRes.updatedParty, BattleAction.UseMove(3))
    assertEquals(StatusCondition.PARALYSIS, statusRes.updatedBattle.enemyStatus)
  }

  // 13. Speed-based turn order & priority
  @Test
  fun `13 faster pokemon acts first unless slower pokemon uses higher priority move`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val slowQuick = makeOwned(speciesId = 25, level = 20, hp = 10, maxHp = 80, speed = 5, moves = listOf(
      PokemonMove("Quick Attack", "normal", 60, 100, 30, 30, "Physical", priority = 1),
    ))
    val battle = engine.startBattle(speciesById(1), 5, "Emerald Forest", false, null, listOf(slowQuick), 0)
      .copy(enemyCurrentHp = 5, enemySpeed = 120)

    val turn = engine.executeTurn(battle, listOf(slowQuick), BattleAction.UseMove(0))
    assertEquals(BattleOutcome.VICTORY, turn.updatedBattle.outcome)
    assertFalse("Priority move should KO faster enemy before it acts", turn.enemyAttacked)
  }

  // 14. Battle item usage (Potion, Full Heal, Revive)
  @Test
  fun `14 battle items restore HP, cure status conditions, and revive fainted allies`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val useItem = UseBattleItemUseCase(engine)
    val party = listOf(
      makeOwned(uid = 1L, speciesId = 7, hp = 20, maxHp = 80, status = StatusCondition.POISON),
      makeOwned(uid = 2L, speciesId = 4, hp = 0, maxHp = 80),
    )
    val passiveBattle = engine.startBattle(speciesById(1), 5, "Emerald Forest", false, null, party, 0)
      .copy(enemyMoves = listOf(PokemonMove("Splash", "normal", 0, 100, 40, 40, "Status")))

    val fullHeal = InventoryItem("full_heal", "Full Heal", ItemCategory.POTION, 2, "Cures status", 200, 0)
    val cured = useItem(passiveBattle, party, fullHeal)
    assertTrue(cured.turnAccepted)
    assertEquals(StatusCondition.NONE, cured.updatedBattle.playerStatus)
    assertEquals(StatusCondition.NONE, cured.updatedParty[0].statusCondition)

    val potion = InventoryItem("potion", "Potion", ItemCategory.POTION, 3, "Heals 35 HP", 120, 35)
    val healed = useItem(cured.updatedBattle, cured.updatedParty, potion)
    assertTrue(healed.turnAccepted)
    assertEquals(55, healed.updatedParty[0].currentHp)

    val revive = InventoryItem("revive", "Revive", ItemCategory.POTION, 1, "Revives 50%", 450, 50)
    val revived = useItem(healed.updatedBattle, healed.updatedParty, revive, targetPartyIndex = 1)
    assertTrue(revived.turnAccepted)
    assertEquals(40, revived.updatedParty[1].currentHp)
    assertFalse(revived.updatedParty[1].isFainted)
  }

  // 15. XP rewards
  @Test
  fun `15 trainer multi-pokemon victory yields higher XP and coins than single wild victory`() {
    val calcRewards = CalculateBattleRewardsUseCase()
    val party = listOf(makeOwned(speciesId = 4, level = 12))
    val engine = BattleEngine()
    val wildWin = engine.startBattle(speciesById(1), 10, "Emerald Forest", false, null, party, 0)
      .copy(outcome = BattleOutcome.VICTORY)
    val roster = listOf(
      PlayablePokemonMapper.toTrainerBattleMember(speciesById(1), 10),
      PlayablePokemonMapper.toTrainerBattleMember(speciesById(7), 10),
    )
    val trainerWin = engine.startBattle(speciesById(1), 10, "Emerald Forest", true, "Ace Trainer", party, 0, trainerRoster = roster)
      .copy(outcome = BattleOutcome.VICTORY)

    val wildRewards = calcRewards(wildWin)
    val trainerRewards = calcRewards(trainerWin)
    assertTrue(wildRewards.expGain > 0 && wildRewards.coinsGain > 0)
    assertTrue(trainerRewards.expGain > wildRewards.expGain)
    assertTrue(trainerRewards.coinsGain > wildRewards.coinsGain)
  }

  // 16. Level-up after battle
  @Test
  fun `16 post-battle XP reward levels up pokemon and recalculates stats`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java).allowMainThreadQueries().build()
    try {
      val repo = GameRepository(db, PokemonApiService.create())
      repo.startNewGame("Ash", starterSpeciesId = 4) // Lv.5 Charmander (needs 350 XP)
      val starter = db.ownedPokemonDao().getAllOwnedOnce().first().toDomain()
      val outcome = repo.grantExpDetailed(starter.uid, 400)
      assertEquals(6, outcome.updatedPokemon.level)
      assertTrue(outcome.updatedPokemon.maxHp >= starter.maxHp)
    } finally {
      db.close()
    }
  }

  // 17. Trainer battle with multiple Pokémon + strategic AI + RUN blocked
  @Test
  fun `17 trainer battle sends out next pokemon, blocks escape, and AI picks super effective move`() {
    val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
    val roster = listOf(
      TrainerBattleMember(
        species = speciesById(1),
        level = 5,
        currentHp = 5,
        maxHp = 30,
        attack = 30,
        defense = 30,
        specialAttack = 30,
        specialDefense = 30,
        speed = 10,
        abilityName = "Overgrow",
        moves = listOf(PokemonMove("Tackle", "normal", 35, 100, 35, 35, "Physical")),
      ),
      PlayablePokemonMapper.toTrainerBattleMember(speciesById(7), 8),
    )
    val party = listOf(makeOwned(speciesId = 4, level = 20, speed = 90, moves = listOf(
      PokemonMove("Flamethrower", "fire", 90, 100, 15, 15, "Special"),
    )))
    val battle = engine.startBattle(speciesById(1), 5, "Emerald Forest", true, "Leader Maya", party, 0, trainerRoster = roster)

    // Cannot run from trainer battle
    val runAttempt = engine.attemptEscape(battle, party)
    assertFalse(runAttempt.escaped)
    assertEquals(BattleOutcome.ONGOING, runAttempt.updatedBattle.outcome)

    // Knock out first pokemon -> trainer sends out Squirtle
    val turn = engine.executeTurn(battle, party, BattleAction.UseMove(0))
    assertEquals(BattleOutcome.ONGOING, turn.updatedBattle.outcome)
    assertEquals(1, turn.updatedBattle.activeEnemyIndex)
    assertEquals(7, turn.updatedBattle.enemySpecies.id)

    // Strategic AI selects Water Gun (super effective) over Tackle against Fire-type Charmander
    val selectMove = SelectBattleMoveUseCase(FixedRandom(floats = listOf(0.1f)))
    val aiChoice = selectMove(
      enemyMoves = listOf(
        PokemonMove("Tackle", "normal", 40, 100, 35, 35, "Physical"),
        PokemonMove("Water Gun", "water", 40, 100, 25, 25, "Special"),
      ),
      attacker = BattleCombatant("Squirtle", "water", null, 12, 50, 50, 40, 40, 45, 45, 35),
      defender = BattleCombatant("Charmander", "fire", null, 12, 50, 50, 40, 40, 45, 45, 45),
      difficulty = BattleAiDifficulty.BOSS_TACTICAL,
    )
    assertEquals(1, aiChoice)
  }

  // 18. Repeated reward prevention
  @Test
  fun `18 rewards cannot be calculated twice once rewardsClaimed is true`() {
    val calc = CalculateBattleRewardsUseCase()
    val endBattle = EndBattleUseCase(calc)
    val party = listOf(makeOwned(speciesId = 7, level = 10))
    val won = BattleEngine().startBattle(speciesById(4), 10, "Emerald Forest", false, null, party, 0)
      .copy(outcome = BattleOutcome.VICTORY)

    val first = calc(won)
    assertTrue(first.expGain > 0)

    val claimed = won.copy(rewardsClaimed = true, earnedExp = first.expGain, earnedCoins = first.coinsGain)
    val second = calc(claimed)
    assertEquals(0, second.expGain)
    assertEquals(0, second.coinsGain)

    val summary = endBattle(claimed)
    assertEquals(first.expGain, summary.rewards.expGain)
  }

  // 19. App lifecycle interruption safety
  @Test
  fun `19 paused battle animating state safely resets without losing turn integrity`() {
    val party = listOf(makeOwned(speciesId = 7, level = 10, hp = 45, maxHp = 60))
    val engine = BattleEngine()
    val midAnim = engine.startBattle(speciesById(1), 8, "Emerald Forest", false, null, party, 0)
      .copy(isAnimating = true, isThrowingBall = true, captureBallShakes = 2, isPlayerTurn = false)

    val recovered =
      if (midAnim.isAnimating && midAnim.outcome == BattleOutcome.ONGOING) {
        midAnim.copy(isAnimating = false, isThrowingBall = false, captureBallShakes = 0, isPlayerTurn = true)
      } else midAnim

    assertFalse(recovered.isAnimating)
    assertFalse(recovered.isThrowingBall)
    assertTrue(recovered.isPlayerTurn)
    val nextTurn = engine.executeTurn(recovered, party, BattleAction.UseMove(0))
    assertTrue(nextTurn.turnAccepted)
  }

  // 20. Save/load consistency across DB reopen
  @Test
  fun `20 battle HP, PP, status, and post-battle XP persist across Room database reopen`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "battle_persist_${UUID.randomUUID()}.db"
    var db = Room.databaseBuilder(context, PokeRealmDatabase::class.java, dbName).allowMainThreadQueries().build()
    try {
      val repo = GameRepository(db, PokemonApiService.create())
      repo.startNewGame("Red", starterSpeciesId = 7)
      val starter = db.ownedPokemonDao().getAllOwnedOnce().first().toDomain()
      val engine = BattleEngine(FixedRandom(ints = listOf(5, 10)))
      val battle = engine.startBattle(speciesById(4), 5, "Emerald Forest", false, null, listOf(starter), 0)
        .copy(enemyCurrentHp = 100, enemyMaxHp = 100)

      val turn = engine.executeTurn(battle, listOf(starter), BattleAction.UseMove(0))
      val afterMon = turn.updatedParty.first()
      db.ownedPokemonDao().insert(OwnedPokemonEntity.fromDomain(afterMon))
      repo.grantExpDetailed(afterMon.uid, 60)

      db.close()
      db = Room.databaseBuilder(context, PokeRealmDatabase::class.java, dbName).allowMainThreadQueries().build()

      val reloaded = db.ownedPokemonDao().getAllOwnedOnce().firstOrNull { it.uid == starter.uid }?.toDomain()
      assertNotNull(reloaded)
      assertEquals(afterMon.currentHp, reloaded!!.currentHp)
      assertEquals(afterMon.moves[0].currentPp, reloaded.moves[0].currentPp)
      assertEquals(60, reloaded.exp)
    } finally {
      db.close()
      context.deleteDatabase(dbName)
    }
  }

  @Test
  fun `21 overworld NPC trainer profiles build valid multi-Pokemon 1v1 rosters`() = runTest {
    val npcIds =
      listOf(
        "npc_ranger_rowan",
        "npc_explorer_pip",
        "npc_mariner_cora",
        "npc_diver_kai",
        "npc_climber_nora",
        "npc_scholar_lyra",
        "npc_researcher_mira",
        "npc_elder_solon",
      )
    for (id in npcIds) {
      val profile = com.example.domain.battle.TrainerBattleManager.npcTrainerProfile(id)
      assertNotNull("Expected trainer profile for $id", profile)
      assertTrue("Expected multi-Pokemon roster for $id", profile!!.team.size >= 2)
      val lead = speciesById(profile.leadSlot.speciesId)
      val request =
        com.example.domain.model.AdventureBattleRequest(
          species = lead,
          level = profile.leadSlot.level,
          locationId = "emerald_grove",
          locationName = "Emerald Grove",
          isTrainerBattle = true,
          trainerName = "Trainer $id",
          customIntroLog = profile.introLine,
          customRosterSpeciesLevels = profile.team.map { it.speciesId to it.level },
        )
      val roster =
        com.example.domain.battle.TrainerBattleManager.buildAdventureTrainerRoster(request) { speciesId ->
          SeedCatalog.initialSpecies.firstOrNull { it.id == speciesId }
        }
      assertEquals(profile.team.size, roster.size)
      assertEquals(profile.leadSlot.speciesId, roster.first().species.id)
      assertEquals(profile.leadSlot.level, roster.first().level)
      assertTrue(roster.all { it.moves.isNotEmpty() && it.maxHp > 0 })
    }
  }
}

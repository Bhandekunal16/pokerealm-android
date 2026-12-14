package com.example

import com.example.domain.battle.BattleRandom
import com.example.domain.battle.PvpAction
import com.example.domain.battle.PvpBattleResolver
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpJsonCodec
import com.example.domain.battle.PvpPokemonSlot
import com.example.domain.battle.PvpRoomCodeGenerator
import com.example.domain.battle.PvpTurnSummary
import com.example.domain.battle.StatusCondition
import com.example.domain.model.PokemonMove
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PvpBattleResolverTest {

  private class FixedRandom(
    private val intVal: Int = 50,
    private val boolVal: Boolean = true,
  ) : BattleRandom {
    override fun nextInt(until: Int): Int = if (until <= 1) 0 else intVal.coerceIn(0, until - 1)

    override fun nextInt(from: Int, until: Int): Int = from

    override fun nextFloat(): Float = 0.5f

    override fun nextBoolean(): Boolean = boolVal
  }

  private fun sampleSlot(
    id: Int = 25,
    name: String = "Pikachu",
    type: String = "electric",
    hp: Int = 50,
    maxHp: Int = 50,
    speed: Int = 40,
    attack: Int = 35,
    spAtk: Int = 35,
    moves: List<PokemonMove> =
      listOf(
        PokemonMove(
          name = "Thunderbolt",
          type = "electric",
          power = 90,
          accuracy = 100,
          maxPp = 15,
          currentPp = 15,
          category = "Special",
        ),
        PokemonMove(
          name = "Quick Attack",
          type = "normal",
          power = 40,
          accuracy = 100,
          maxPp = 30,
          currentPp = 30,
          category = "Physical",
          priority = 1,
        ),
      ),
    status: StatusCondition = StatusCondition.NONE,
  ) =
    PvpPokemonSlot(
      speciesId = id,
      speciesName = name.lowercase(),
      displayName = name,
      level = 20,
      currentHp = hp,
      maxHp = maxHp,
      attack = attack,
      defense = 25,
      specialAttack = spAtk,
      specialDefense = 25,
      speed = speed,
      primaryType = type,
      moves = moves,
      status = status,
    )

  private fun sampleRoom(
    hostTeam: List<PvpPokemonSlot>,
    guestTeam: List<PvpPokemonSlot>,
  ) =
    PvpBattleRoom(
      roomCode = "K7M4NP",
      hostUid = "host_uid",
      hostName = "Ash",
      guestUid = "guest_uid",
      guestName = "Misty",
      memberUids = listOf("host_uid", "guest_uid"),
      status = PvpBattleStatus.ACTIVE,
      turnNumber = 1,
      hostTeam = hostTeam,
      guestTeam = guestTeam,
      hostActiveIndex = 0,
      guestActiveIndex = 0,
      hostAction = "",
      guestAction = "",
      hostNeedsSwitch = false,
      guestNeedsSwitch = false,
      winnerUid = "",
      battleLog = "",
      lastTurnSummary = null,
    )

  @Test
  fun roomCodeGeneratorProducesValidUnambiguousCodes() {
    repeat(40) {
      val code = PvpRoomCodeGenerator.generate()
      assertEquals(6, code.length)
      assertTrue("Code $code should match regex", PvpRoomCodeGenerator.isValid(code))
      assertFalse(code.contains('0'))
      assertFalse(code.contains('O'))
      assertFalse(code.contains('1'))
      assertFalse(code.contains('I'))
    }
    assertEquals("K7M4NP", PvpRoomCodeGenerator.sanitize("k7-m4 np!"))
    assertFalse(PvpRoomCodeGenerator.isValid("ABC01Z"))
  }

  @Test
  fun actionEncodeDecodeRoundTrip() {
    assertEquals(PvpAction.UseMove(2), PvpAction.decode(PvpAction.UseMove(2).encode()))
    assertEquals(PvpAction.SwitchPokemon(4), PvpAction.decode(PvpAction.SwitchPokemon(4).encode()))
    assertEquals(PvpAction.Struggle, PvpAction.decode(PvpAction.Struggle.encode()))
  }

  @Test
  fun jsonCodecRoundTripsTeamAndSummary() {
    val team = listOf(sampleSlot(status = StatusCondition.PARALYSIS))
    val decoded = PvpJsonCodec.decodeTeam(PvpJsonCodec.encodeTeam(team))
    assertEquals(1, decoded.size)
    assertEquals("Pikachu", decoded[0].displayName)
    assertEquals(StatusCondition.PARALYSIS, decoded[0].status)
    assertEquals(2, decoded[0].moves.size)
    assertEquals(1, decoded[0].moves[1].priority)

    val summary =
      PvpTurnSummary(
        turn = 3,
        damageToHost = 12,
        damageToGuest = 28,
        hostCrit = true,
        guestMoveName = "Water Gun",
        logs = listOf("Pikachu used Thunderbolt!", "A critical hit!"),
      )
    val decodedSummary = PvpJsonCodec.decodeSummary(PvpJsonCodec.encodeSummary(summary))
    assertNotNull(decodedSummary)
    assertEquals(3, decodedSummary!!.turn)
    assertEquals(28, decodedSummary.damageToGuest)
    assertTrue(decodedSummary.hostCrit)
    assertEquals(2, decodedSummary.logs.size)
  }

  @Test
  fun fasterPokemonOrPriorityMoveActsFirstAndTriggersForcedSwitch() {
    val resolver = PvpBattleResolver(random = FixedRandom(intVal = 10))
    val hostLead = sampleSlot(name = "Pikachu", type = "electric", hp = 60, maxHp = 60, speed = 55)
    val guestLead = sampleSlot(id = 7, name = "Squirtle", type = "water", hp = 10, maxHp = 60, speed = 25)
    val guestBench = sampleSlot(id = 120, name = "Staryu", type = "water", hp = 60, maxHp = 60, speed = 45)
    val room = sampleRoom(listOf(hostLead), listOf(guestLead, guestBench))

    val res = resolver.resolveTurn(room, PvpAction.UseMove(0), PvpAction.UseMove(0))

    assertEquals(2, res.nextTurnNumber)
    assertEquals(PvpBattleStatus.ACTIVE, res.status)
    assertEquals(0, res.guestTeam[0].currentHp)
    assertTrue(res.guestNeedsSwitch)
    assertFalse(res.hostNeedsSwitch)
    // Squirtle fainted before attacking, so Pikachu takes 0 damage
    assertEquals(60, res.hostTeam[0].currentHp)
    assertEquals(14, res.hostTeam[0].moves[0].currentPp)
  }

  @Test
  fun knockingOutLastOpponentPokemonFinishesMatchWithWinner() {
    val resolver = PvpBattleResolver(random = FixedRandom(intVal = 10))
    val hostLead = sampleSlot(name = "Pikachu", type = "electric", hp = 60, maxHp = 60, speed = 55)
    val guestOnly = sampleSlot(id = 7, name = "Squirtle", type = "water", hp = 8, maxHp = 60, speed = 20)
    val room = sampleRoom(listOf(hostLead), listOf(guestOnly))

    val res = resolver.resolveTurn(room, PvpAction.UseMove(0), PvpAction.UseMove(0))

    assertEquals(PvpBattleStatus.FINISHED, res.status)
    assertEquals("host_uid", res.winnerUid)
    assertFalse(res.guestNeedsSwitch)
  }

  @Test
  fun switchOccursBeforeOpponentAttack() {
    val resolver = PvpBattleResolver(random = FixedRandom(intVal = 10))
    val hostLead = sampleSlot(name = "Pikachu", type = "electric", hp = 60, maxHp = 60, speed = 60)
    val guestLead = sampleSlot(id = 7, name = "Squirtle", type = "water", hp = 60, maxHp = 60, speed = 20)
    val guestGround = sampleSlot(id = 50, name = "Diglett", type = "ground", hp = 60, maxHp = 60, speed = 35)
    val room = sampleRoom(listOf(hostLead), listOf(guestLead, guestGround))

    val res = resolver.resolveTurn(room, PvpAction.UseMove(0), PvpAction.SwitchPokemon(1))

    assertEquals(1, res.guestActiveIndex)
    // Electric move does 0 damage to Ground-type Diglett after the switch
    assertEquals(60, res.guestTeam[1].currentHp)
    assertEquals(60, res.guestTeam[0].currentHp)
  }

  @Test
  fun struggleFallbackAppliesWhenAllMovesHaveZeroPp() {
    val resolver = PvpBattleResolver(random = FixedRandom(intVal = 10))
    val emptyMove =
      PokemonMove(
        name = "Tackle",
        type = "normal",
        power = 40,
        accuracy = 100,
        maxPp = 10,
        currentPp = 0,
        category = "Physical",
      )
    val hostLead = sampleSlot(name = "Eevee", type = "normal", hp = 80, maxHp = 80, speed = 50, moves = listOf(emptyMove))
    val guestLead = sampleSlot(id = 1, name = "Bulbasaur", type = "grass", hp = 80, maxHp = 80, speed = 20)
    val room = sampleRoom(listOf(hostLead), listOf(guestLead))

    val res = resolver.resolveTurn(room, PvpAction.Struggle, PvpAction.UseMove(1))

    assertEquals("Struggle", res.summary.hostMoveName)
    assertTrue("Guest should take damage from Struggle", res.guestTeam[0].currentHp < 80)
    assertTrue("Host should take Struggle recoil", res.battleLog.contains("recoil", ignoreCase = true))
  }
}

package com.example

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.example.data.local.SeedCatalog
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpPokemonSlot
import com.example.domain.battle.StatusCondition
import com.example.domain.battle.TrainerBattleMember
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.CloudSaveBundle
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.model.SyncConflictInfo
import com.example.domain.model.TrainerProfile
import com.example.domain.model.UserAccount
import com.example.domain.model.WeatherState
import org.junit.Assert.assertTrue

internal object ResponsiveTestFixtures {

  fun sampleOwned(speciesId: Int = 25, uid: Long = 1L, inParty: Boolean = true): OwnedPokemon {
    val species = SeedCatalog.initialSpecies.first { it.id == speciesId }
    return PlayablePokemonMapper.toOwnedPokemon(
      species = species,
      level = 12,
      inParty = inParty,
      slot = 0,
      biome = "Verdant Meadow",
    ).copy(uid = uid)
  }

  fun sampleBattle(): BattleState {
    val bulbasaur = SeedCatalog.initialSpecies.first { it.id == 1 }
    val moves = listOf(PokemonMove("Vine Whip", "grass", power = 45, accuracy = 100, maxPp = 25))
    return BattleState(
      isTrainerBattle = true,
      trainerName = "Rival Gary",
      zoneName = "Verdant Meadow",
      enemySpecies = bulbasaur,
      enemyLevel = 7,
      enemyCurrentHp = 18,
      enemyMaxHp = 26,
      enemyAttack = 12,
      enemyDefense = 12,
      enemySpeed = 11,
      enemyMoves = moves,
      enemyStatus = StatusCondition.BURN,
      activePartyIndex = 0,
      enemyRoster =
        listOf(
          TrainerBattleMember(
            species = bulbasaur,
            level = 7,
            currentHp = 18,
            maxHp = 26,
            attack = 12,
            defense = 12,
            specialAttack = 14,
            specialDefense = 14,
            speed = 11,
            moves = moves,
            abilityName = "Overgrow",
            status = StatusCondition.BURN,
          )
        ),
      battleLog = "It's super effective!",
      isPlayerTurn = true,
      isAnimating = false,
      subMenu = BattleSubMenu.MAIN,
      outcome = BattleOutcome.ONGOING,
      weather = WeatherState.CLEAR,
    )
  }

  fun sampleConflict(): SyncConflictInfo =
    SyncConflictInfo(
      localLastSavedAt = 1_700_000_000_000L,
      localTrainerName = "LocalAsh",
      localCaughtCount = 10,
      localBadges = 2,
      localCoins = 2806,
      cloudBundle =
        CloudSaveBundle(
          account = UserAccount(uid = "uid-1", displayName = "CloudAsh", email = "cloud@example.com"),
          trainer = TrainerProfile(name = "CloudAsh", coins = 3200, badges = 2, lastSavedAt = 1_700_000_050_000L),
          ownedPokemon = emptyList(),
          inventory = emptyList(),
          pokedexEntries = emptyList(),
          syncVersion = 282L,
        ),
      reason = "Another device updated Cloud Save to v282 during upload.",
    )

  fun samplePvpRoom(): PvpBattleRoom {
    val slot = PvpPokemonSlot.fromOwnedPokemonHealed(sampleOwned(speciesId = 25, uid = 5L))
    return PvpBattleRoom(
      roomCode = "ABC234",
      hostUid = "host-1",
      hostName = "Ashwin",
      guestUid = "guest-2",
      guestName = "Rival",
      memberUids = listOf("host-1", "guest-2"),
      status = PvpBattleStatus.ACTIVE,
      turnNumber = 1,
      hostTeam = listOf(slot),
      guestTeam = listOf(slot),
      hostActiveIndex = 0,
      guestActiveIndex = 0,
      hostAction = "",
      guestAction = "",
      hostNeedsSwitch = false,
      guestNeedsSwitch = false,
      winnerUid = "",
      battleLog = "PvP Battle Started!",
      lastTurnSummary = null,
    )
  }

  fun assertContainedInRoot(
    rule: ComposeContentTestRule,
    node: SemanticsNodeInteraction,
    tolerancePx: Float = 4f,
  ) {
    node.assertIsDisplayed()
    val rootBounds: Rect =
      rule.onAllNodes(isRoot())
        .fetchSemanticsNodes()
        .maxByOrNull { it.boundsInRoot.width * it.boundsInRoot.height }!!
        .boundsInRoot
    val childNode: SemanticsNode = node.fetchSemanticsNode()
    val bounds = childNode.boundsInRoot
    assertTrue(
      "Expected node bounds $bounds to fit horizontally within root $rootBounds",
      bounds.left >= rootBounds.left - tolerancePx && bounds.right <= rootBounds.right + tolerancePx,
    )
    assertTrue(
      "Expected node bounds $bounds to fit vertically within root $rootBounds",
      bounds.top >= rootBounds.top - tolerancePx && bounds.bottom <= rootBounds.bottom + tolerancePx,
    )
  }
}

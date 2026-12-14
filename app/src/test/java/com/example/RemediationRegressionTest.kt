package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdventureCatalog
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.PokedexEntryEntity
import com.example.data.local.SeedCatalog
import com.example.data.remote.PokemonApiService
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.battle.BattleAction
import com.example.domain.battle.BattleEngine
import com.example.domain.battle.BattleRandom
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpPokemonSlot
import com.example.domain.model.Achievement
import com.example.domain.model.BattleOutcome
import com.example.domain.model.ItemCategory
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokemonMove
import com.example.domain.repository.AdventureRewardGateway
import com.example.domain.usecase.TransferPokemonResult
import com.example.world.AdventureWorldEngine
import com.example.ui.screens.PvpArenaView
import com.example.ui.screens.PvpBattleScreen
import com.example.ui.theme.PokeRealmTheme
import com.example.ui.viewmodel.PvpUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi", application = PokeRealmApp::class)
class RemediationRegressionTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  private class CancellingPokemonApiService : PokemonApiService {
    override suspend fun getPokemonList(type: String, limit: Int, offset: Int): Response<ResponseBody> =
      throw CancellationException("Simulated coroutine cancellation")

    override suspend fun getPokemonDetail(type: String, value: String): Response<ResponseBody> =
      throw CancellationException("Simulated coroutine cancellation")

    override suspend fun getMoveDetail(type: String, value: String): Response<ResponseBody> =
      throw CancellationException("Simulated coroutine cancellation")

    override suspend fun getAbilityDetail(type: String, value: String): Response<ResponseBody> =
      throw CancellationException("Simulated coroutine cancellation")

    override suspend fun getTypeDetail(type: String, value: String): Response<ResponseBody> =
      throw CancellationException("Simulated coroutine cancellation")
  }

  private class DeterministicRandom : BattleRandom {
    override fun nextInt(until: Int): Int = 0

    override fun nextInt(from: Int, until: Int): Int = from

    override fun nextFloat(): Float = 0.5f

    override fun nextBoolean(): Boolean = true
  }

  @Test
  fun `PokemonCatalogRepository syncFullCatalog rethrows CancellationException instead of returning failure`() =
    runTest {
      val repo = PokemonCatalogRepository(db = db, api = CancellingPokemonApiService())
      var caughtCancellation = false
      try {
        repo.syncFullCatalog(forceRefresh = true)
      } catch (_: CancellationException) {
        caughtCancellation = true
      }
      assertTrue("CancellationException MUST propagate out of syncFullCatalog", caughtCancellation)
    }

  @Test
  fun `GameRepository handles empty database snapshot and invalid transfer targets without throwing`() =
    runBlocking {
      val repo = GameRepository(db, CancellingPokemonApiService())
      assertNull(repo.getFullLocalSnapshot())

      repo.startNewGame("NullGuard", starterSpeciesId = 4)
      val invalidTransfer =
        repo.transferPokemonAtomically(
          targetUid = 999_999L,
          recipientUid = null,
          xpRewardIfDuplicate = 100,
          isInActiveBattle = false,
        )
      assertTrue(invalidTransfer is TransferPokemonResult.Rejected)

      val missingPuzzle = AdventureWorldEngine.findPuzzleAffectingTile(location = AdventureCatalog.locations.first(), x = -1, y = -1)
      assertNull(missingPuzzle)
    }

  @Test
  fun `PokedexEntry domain mapping and pure AdventureRewardGateway contract remain decoupled from Room entities`() {
    val domainEntry =
      PokedexEntry(
        speciesId = 25,
        seen = true,
        caught = true,
        firstSeenAt = 1_700_000_000_000L,
        caughtAt = 1_700_000_005_000L,
      )
    val entity = PokedexEntryEntity.fromDomain(domainEntry)
    assertEquals(domainEntry, entity.toDomain())

    val fakeGateway =
      object : AdventureRewardGateway {
        var coinsAwarded = 0
        var healed = false
        override fun resolveItemDisplayMetadata(itemId: String): Pair<String, ItemCategory> =
          "Hyper Potion" to ItemCategory.POTION

        override suspend fun grantAdventureReward(coins: Int, itemId: String?, itemQty: Int) {
          coinsAwarded += coins
        }

        override suspend fun healParty() {
          healed = true
        }

        override suspend fun unlockAdventureAchievement(id: String, title: String, description: String): Achievement? =
          null
      }

    runBlocking {
      fakeGateway.grantAdventureReward(150, "hyper_potion", 1)
      fakeGateway.healParty()
    }
    assertEquals(150, fakeGateway.coinsAwarded)
    assertTrue(fakeGateway.healed)
  }

  @Test
  fun `PvpBattleScreen enforces minimum 48dp touch targets and dismisses error banner`() {
    var cleared = false
    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        PvpBattleScreen(
          uiState = PvpUiState(errorMessage = "Room code unavailable"),
          currentUid = "uid_1",
          isAuthBusy = false,
          trainerName = "Ash",
          party = emptyList(),
          onSignInWithGoogle = {},
          onJoinCodeChanged = {},
          onCreateRoom = {},
          onJoinRoom = {},
          onSubmitMove = {},
          onSubmitSwitch = {},
          onCancelWaitingRoom = {},
          onForfeitBattle = {},
          onLeaveRoomToLobby = {},
          onClearError = { cleared = true },
          onClose = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pvp_back_button")
      .assertIsDisplayed()
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)

    composeTestRule.onNodeWithTag("pvp_dismiss_error_button")
      .assertIsDisplayed()
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)
      .performClick()

    assertTrue(cleared)
  }

  @Test
  fun `PvpArenaView enforces minimum 48dp touch targets for top bar and command navigation`() {
    val pikachuSlot =
      PvpPokemonSlot(
        speciesId = 25,
        speciesName = "pikachu",
        displayName = "Pikachu",
        level = 20,
        currentHp = 50,
        maxHp = 50,
        attack = 35,
        defense = 25,
        specialAttack = 40,
        specialDefense = 28,
        speed = 45,
        primaryType = "electric",
        moves = listOf(PokemonMove("Thunderbolt", "electric", power = 90, accuracy = 100, maxPp = 15, currentPp = 15)),
      )
    val room =
      PvpBattleRoom(
        roomCode = "K7M4NP",
        status = PvpBattleStatus.ACTIVE,
        hostUid = "host_uid",
        hostName = "Ash",
        guestUid = "guest_uid",
        guestName = "Misty",
        memberUids = listOf("host_uid", "guest_uid"),
        turnNumber = 1,
        hostTeam = listOf(pikachuSlot),
        guestTeam = listOf(pikachuSlot.copy(speciesId = 7, speciesName = "squirtle", displayName = "Squirtle", primaryType = "water")),
        hostActiveIndex = 0,
        guestActiveIndex = 0,
        hostAction = "",
        guestAction = "",
        hostNeedsSwitch = false,
        guestNeedsSwitch = false,
        winnerUid = "",
        battleLog = "Battle started!",
        lastTurnSummary = null,
      )
    var dismissedErr = false

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        PvpArenaView(
          room = room,
          currentUid = "host_uid",
          errorMessage = "Temporary connection warning",
          onSubmitMove = {},
          onSubmitSwitch = {},
          onRequestForfeit = {},
          onClearError = { dismissedErr = true },
          onBackToLobby = {},
          onExit = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pvp_arena_exit_button")
      .assertIsDisplayed()
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)

    composeTestRule.onNodeWithTag("pvp_arena_dismiss_error_button")
      .assertIsDisplayed()
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    assertTrue(dismissedErr)

    composeTestRule.onNodeWithTag("pvp_fight_button")
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pvp_moves_back_button")
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
  }

  @Test
  fun `split catalogs and modular BattleEngine preserve expected species, locations, and turn execution`() {
    assertEquals(40, SeedCatalog.initialSpecies.size)
    assertEquals(40, SeedCatalog.initialSpecies.map { it.id }.toSet().size)
    assertTrue(SeedCatalog.zones.isNotEmpty())

    assertEquals(11, AdventureCatalog.locations.size)
    assertEquals(11, AdventureCatalog.locations.map { it.id }.toSet().size)
    assertTrue(AdventureCatalog.quests.isNotEmpty())

    val engine = BattleEngine(random = DeterministicRandom())
    val charizard = SeedCatalog.initialSpecies.first { it.id == 6 }
    val bulbasaur = SeedCatalog.initialSpecies.first { it.id == 1 }
    val party = listOf(PlayablePokemonMapper.toOwnedPokemon(charizard, level = 25, inParty = true, slot = 0, biome = "Ridge"))
    val battle = engine.startBattle(bulbasaur, level = 4, zoneName = "Meadow", isTrainerBattle = false, trainerName = null, party = party, activePartyIndex = 0)
    val result = engine.executeTurn(battle, party, BattleAction.UseMove(0))
    assertTrue(result.turnAccepted)
    assertEquals(BattleOutcome.VICTORY, result.updatedBattle.outcome)
  }

  @Test
  fun `PvpArenaView renders compact balanced action buttons, equal secondary row, and outcome controls`() {
    val pikachuSlot =
      PvpPokemonSlot(
        speciesId = 25,
        speciesName = "pikachu",
        displayName = "Pikachu",
        level = 20,
        currentHp = 50,
        maxHp = 50,
        attack = 35,
        defense = 25,
        specialAttack = 40,
        specialDefense = 28,
        speed = 45,
        primaryType = "electric",
        moves = listOf(PokemonMove("Thunderbolt", "electric", power = 90, accuracy = 100, maxPp = 15, currentPp = 15)),
      )
    val charmanderSlot =
      pikachuSlot.copy(
        speciesId = 4,
        speciesName = "charmander",
        displayName = "Charmander",
        primaryType = "fire",
        moves = listOf(PokemonMove("Ember", "fire", power = 40, accuracy = 100, maxPp = 25, currentPp = 25)),
      )
    val activeRoom =
      PvpBattleRoom(
        roomCode = "K7M4NP",
        status = PvpBattleStatus.ACTIVE,
        hostUid = "host_uid",
        hostName = "Ash",
        guestUid = "guest_uid",
        guestName = "Misty",
        memberUids = listOf("host_uid", "guest_uid"),
        turnNumber = 2,
        hostTeam = listOf(pikachuSlot, charmanderSlot),
        guestTeam = listOf(pikachuSlot.copy(speciesId = 7, speciesName = "squirtle", displayName = "Squirtle", primaryType = "water")),
        hostActiveIndex = 0,
        guestActiveIndex = 0,
        hostAction = "",
        guestAction = "",
        hostNeedsSwitch = false,
        guestNeedsSwitch = false,
        winnerUid = "",
        battleLog = "Turn 1: Pikachu used Thunderbolt! Squirtle used Water Gun!",
        lastTurnSummary = null,
      )
    var roomState by mutableStateOf<PvpBattleRoom?>(activeRoom)
    var forfeitRequested = false

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        roomState?.let { room ->
          PvpArenaView(
            room = room,
            currentUid = "host_uid",
            errorMessage = null,
            restoreImmersiveOnExit = false,
            onSubmitMove = {},
            onSubmitSwitch = {},
            onRequestForfeit = { forfeitRequested = true },
            onClearError = {},
            onBackToLobby = {},
            onExit = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    val fightBounds = composeTestRule.onNodeWithTag("pvp_fight_button").assertIsDisplayed().getUnclippedBoundsInRoot()
    val pokemonBounds = composeTestRule.onNodeWithTag("pvp_pokemon_button").assertIsDisplayed().getUnclippedBoundsInRoot()
    val forfeitBounds = composeTestRule.onNodeWithTag("pvp_forfeit_button").assertIsDisplayed().getUnclippedBoundsInRoot()
    val logBounds = composeTestRule.onNodeWithTag("pvp_battle_log").assertIsDisplayed().getUnclippedBoundsInRoot()

    // Compact heights (>= 48dp accessible touch target, not stretched into oversized blocks)
    assertTrue("FIGHT should stay compact (<= 64dp), was ${fightBounds.height}", fightBounds.height in 48.dp..64.dp)
    assertTrue("POKÉMON should stay compact (<= 64dp), was ${pokemonBounds.height}", pokemonBounds.height in 48.dp..64.dp)
    assertTrue("FORFEIT should stay compact (<= 64dp), was ${forfeitBounds.height}", forfeitBounds.height in 48.dp..64.dp)
    assertTrue("Battle log should remain compact (<= 80dp), was ${logBounds.height}", logBounds.height <= 80.dp)

    // POKÉMON and FORFEIT form an equally sized horizontal row underneath FIGHT
    assertTrue("FIGHT should sit above POKÉMON row", fightBounds.bottom <= pokemonBounds.top)
    assertEquals(pokemonBounds.top.value, forfeitBounds.top.value, 1.5f)
    assertEquals(pokemonBounds.width.value, forfeitBounds.width.value, 2.0f)

    // Forfeit and switch submenus remain reachable
    composeTestRule.onNodeWithTag("pvp_forfeit_button").performClick()
    assertTrue(forfeitRequested)

    composeTestRule.onNodeWithTag("pvp_pokemon_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pvp_switch_slot_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pvp_switch_back_button").assertHeightIsAtLeast(48.dp).performClick()
    composeTestRule.waitForIdle()

    // Transition to finished state verifies outcome controls & unmount restoration path
    roomState = activeRoom.copy(status = PvpBattleStatus.FINISHED, winnerUid = "host_uid")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pvp_outcome_banner").assertIsDisplayed()
    composeTestRule.onNodeWithText("VICTORY!").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pvp_rematch_lobby_button").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("pvp_finish_exit_button").assertIsDisplayed().assertHeightIsAtLeast(48.dp)

    // Dispose arena view cleanly (exercises DisposableEffect system bar restoration)
    roomState = null
    composeTestRule.waitForIdle()
  }

  @Test
  @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi", application = PokeRealmApp::class)
  fun `PvpArenaView fits all actions, log, and 4-move grid on compact 360x640dp screens`() {
    val moves =
      listOf(
        PokemonMove("Thunderbolt", "electric", power = 90, accuracy = 100, maxPp = 15, currentPp = 15),
        PokemonMove("Quick Attack", "normal", power = 40, accuracy = 100, maxPp = 30, currentPp = 30),
        PokemonMove("Iron Tail", "steel", power = 100, accuracy = 75, maxPp = 15, currentPp = 15),
        PokemonMove("Volt Switch", "electric", power = 70, accuracy = 100, maxPp = 20, currentPp = 20),
      )
    val pikachuSlot =
      PvpPokemonSlot(
        speciesId = 25,
        speciesName = "pikachu",
        displayName = "Pikachu",
        level = 20,
        currentHp = 50,
        maxHp = 50,
        attack = 35,
        defense = 25,
        specialAttack = 40,
        specialDefense = 28,
        speed = 45,
        primaryType = "electric",
        moves = moves,
      )
    val room =
      PvpBattleRoom(
        roomCode = "COMPACT",
        status = PvpBattleStatus.ACTIVE,
        hostUid = "host_uid",
        hostName = "Ash Ketchum",
        guestUid = "guest_uid",
        guestName = "Misty Waterflower",
        memberUids = listOf("host_uid", "guest_uid"),
        turnNumber = 1,
        hostTeam = listOf(pikachuSlot),
        guestTeam = listOf(pikachuSlot.copy(speciesId = 121, speciesName = "starmie", displayName = "Starmie", primaryType = "water")),
        hostActiveIndex = 0,
        guestActiveIndex = 0,
        hostAction = "",
        guestAction = "",
        hostNeedsSwitch = false,
        guestNeedsSwitch = false,
        winnerUid = "",
        battleLog = "Ash sent out Pikachu! Misty sent out Starmie!",
        lastTurnSummary = null,
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        PvpArenaView(
          room = room,
          currentUid = "host_uid",
          errorMessage = null,
          restoreImmersiveOnExit = true,
          onSubmitMove = {},
          onSubmitSwitch = {},
          onRequestForfeit = {},
          onClearError = {},
          onBackToLobby = {},
          onExit = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pvp_battle_log").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pvp_pokemon_button").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("pvp_forfeit_button").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("pvp_fight_button").assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
    composeTestRule.waitForIdle()

    for (idx in 0..3) {
      composeTestRule.onNodeWithTag("pvp_move_button_$idx").assertIsDisplayed()
    }
  }

  @Test
  @Config(sdk = [34], qualifiers = "w640dp-h360dp-xxhdpi", application = PokeRealmApp::class)
  fun `PvpArenaView scrolls vertically on short landscape VM viewports without clipping buttons`() {
    val pikachuSlot =
      PvpPokemonSlot(
        speciesId = 25,
        speciesName = "pikachu",
        displayName = "Pikachu",
        level = 20,
        currentHp = 50,
        maxHp = 50,
        attack = 35,
        defense = 25,
        specialAttack = 40,
        specialDefense = 28,
        speed = 45,
        primaryType = "electric",
        moves = listOf(PokemonMove("Thunderbolt", "electric", power = 90, accuracy = 100, maxPp = 15, currentPp = 15)),
      )
    val room =
      PvpBattleRoom(
        roomCode = "LANDSC",
        status = PvpBattleStatus.ACTIVE,
        hostUid = "host_uid",
        hostName = "Ash",
        guestUid = "guest_uid",
        guestName = "Misty",
        memberUids = listOf("host_uid", "guest_uid"),
        turnNumber = 1,
        hostTeam = listOf(pikachuSlot),
        guestTeam = listOf(pikachuSlot.copy(speciesId = 7, speciesName = "squirtle", displayName = "Squirtle", primaryType = "water")),
        hostActiveIndex = 0,
        guestActiveIndex = 0,
        hostAction = "",
        guestAction = "",
        hostNeedsSwitch = false,
        guestNeedsSwitch = false,
        winnerUid = "",
        battleLog = "Battle started!",
        lastTurnSummary = null,
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        PvpArenaView(
          room = room,
          currentUid = "host_uid",
          errorMessage = null,
          onSubmitMove = {},
          onSubmitSwitch = {},
          onRequestForfeit = {},
          onClearError = {},
          onBackToLobby = {},
          onExit = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pvp_fight_button").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("pvp_forfeit_button").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
  }
}

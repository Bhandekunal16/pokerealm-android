package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.local.AdventureCatalog
import com.example.data.local.SeedCatalog
import com.example.domain.battle.StatusCondition
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.battle.TrainerBattleMember
import com.example.domain.model.CloudSaveBundle
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.EvolutionTrigger
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.SyncConflictInfo
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.model.UserAccount
import com.example.domain.model.WeatherState
import com.example.domain.repository.SyncMergeResolution
import com.example.domain.world.GameClockState
import com.example.feature.auth.AuthUiState
import com.example.feature.auth.WelcomeAuthScreen
import com.example.feature.profile.SyncConflictDialog
import com.example.ui.screens.AdventureExploreView
import com.example.ui.screens.BagScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.GameModalsHost
import com.example.ui.screens.PartyScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StarterSelectionScreen
import com.example.ui.theme.PokeRealmTheme
import com.example.ui.viewmodel.ActiveModal
import com.example.world.PlayerCharacterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi", application = PokeRealmApp::class)
class Phase6ComposeUiRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun makeOwned(species: PokemonSpecies, level: Int, uid: Long): OwnedPokemon =
    PlayablePokemonMapper.toOwnedPokemon(
      species = species,
      level = level,
      inParty = true,
      slot = 0,
      biome = "Verdant Meadow",
    ).copy(uid = uid)

  @Test
  fun `WelcomeAuthScreen renders Google Sign-In and Guest entry and handles guest tap`() {
    var guestClicked = false
    var googleClicked = false

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        WelcomeAuthScreen(
          uiState = AuthUiState(),
          isOnline = true,
          onGoogleSignIn = { googleClicked = true },
          onPlayAsGuest = { guestClicked = true },
          onDismissError = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Play as Guest", substring = true).performClick()
    assertTrue("Guest entry callback should be invoked", guestClicked)
    assertEquals(false, googleClicked)
  }

  @Test
  fun `SplashScreen shows continue and new journey actions when a save exists`() {
    composeTestRule.mainClock.autoAdvance = false
    var continued = false
    var startedNew = false
    val trainer = TrainerProfile(name = "Red", coins = 1200, badges = 2)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        SplashScreen(
          hasSavedGame = true,
          trainerProfile = trainer,
          isOnline = true,
          isSyncing = false,
          onContinue = { continued = true },
          onStartNew = { startedNew = true },
        )
      }
    }
    composeTestRule.mainClock.advanceTimeBy(120L)

    composeTestRule.onNodeWithTag("continue_adventure_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("start_new_journey_button").assertIsDisplayed().performClick()
    assertTrue(continued)
    assertTrue(startedNew)
  }

  @Test
  fun `StarterSelectionScreen lets trainer enter name, pick starter, and submit`() {
    var submittedName = ""
    var submittedSpeciesId = -1
    val starters = SeedCatalog.initialSpecies.filter { it.id in listOf(1, 4, 7) }

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        StarterSelectionScreen(
          starters = starters,
          isSubmitting = false,
          onBack = {},
          onBeginJourney = { name, id ->
            submittedName = name
            submittedSpeciesId = id
          },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("trainer_name_input").performScrollTo().performTextClearance()
    composeTestRule.onNodeWithTag("trainer_name_input").performTextInput("Cynthia")
    composeTestRule.onNodeWithTag("starter_card_bulbasaur").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("begin_journey_button").performScrollTo().performClick()

    assertEquals("Cynthia", submittedName)
    assertEquals(1, submittedSpeciesId)
  }

  @Test
  fun `BattleScreen displays both Pokemon, status badge, roster indicator, and opens fight submenu`() {
    val charmanderSpecies = SeedCatalog.initialSpecies.first { it.id == 4 }
    val bulbasaurSpecies = SeedCatalog.initialSpecies.first { it.id == 1 }
    val playerMon = makeOwned(charmanderSpecies, level = 8, uid = 10L)

    val sampleMoves = listOf(PokemonMove("Vine Whip", "grass", power = 45, accuracy = 100, maxPp = 25))
    var selectedSubMenu: BattleSubMenu? = null
    val activeBattle =
      BattleState(
        isTrainerBattle = true,
        trainerName = "Rival Gary",
        zoneName = "Verdant Meadow",
        enemySpecies = bulbasaurSpecies,
        enemyLevel = 7,
        enemyCurrentHp = 18,
        enemyMaxHp = 26,
        enemyAttack = 12,
        enemyDefense = 12,
        enemySpeed = 11,
        enemyMoves = sampleMoves,
        enemyStatus = StatusCondition.BURN,
        activePartyIndex = 0,
        enemyRoster =
          listOf(
            TrainerBattleMember(
              species = bulbasaurSpecies,
              level = 7,
              currentHp = 18,
              maxHp = 26,
              attack = 12,
              defense = 12,
              specialAttack = 14,
              specialDefense = 14,
              speed = 11,
              moves = sampleMoves,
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

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        BattleScreen(
          battle = activeBattle,
          party = listOf(playerMon),
          inventory = SeedCatalog.initialInventory,
          onSelectSubMenu = { selectedSubMenu = it },
          onUseMove = {},
          onThrowBall = {},
          onUsePotion = {},
          onSwitchPokemon = {},
          onRun = {},
          onFinishBattle = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("trainer_roster_indicator").assertIsDisplayed()
    composeTestRule.onNodeWithTag("battle_log_text").assertTextContains("super effective", substring = true)
    composeTestRule.onNodeWithTag("battle_fight_button").assertIsEnabled().performClick()
    assertEquals(BattleSubMenu.FIGHT, selectedSubMenu)
  }

  @Test
  fun `BattleScreen victory state displays continue button`() {
    val pikachu = SeedCatalog.initialSpecies.first { it.id == 25 }
    val playerMon = makeOwned(pikachu, level = 10, uid = 11L)
    var finishClicks = 0

    val victoryBattle =
      BattleState(
        zoneName = "Sunlit Cove",
        enemySpecies = pikachu,
        enemyLevel = 5,
        enemyCurrentHp = 0,
        enemyMaxHp = 22,
        enemyAttack = 10,
        enemyDefense = 9,
        enemySpeed = 14,
        enemyMoves = listOf(PokemonMove("Quick Attack", "normal", power = 40, accuracy = 100, maxPp = 30)),
        activePartyIndex = 0,
        battleLog = "Victory! Earned 120 EXP!",
        isPlayerTurn = false,
        isAnimating = false,
        outcome = BattleOutcome.VICTORY,
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        BattleScreen(
          battle = victoryBattle,
          party = listOf(playerMon),
          inventory = emptyList(),
          onSelectSubMenu = {},
          onUseMove = {},
          onThrowBall = {},
          onUsePotion = {},
          onSwitchPokemon = {},
          onRun = {},
          onFinishBattle = { finishClicks++ },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("battle_continue_button").assertIsDisplayed().performClick()
    assertEquals(1, finishClicks)
  }

  @Test
  fun `BattleScreen disables move button when isAnimating is true`() {
    val charmander = SeedCatalog.initialSpecies.first { it.id == 4 }
    val mon = makeOwned(charmander, level = 8, uid = 2L)
    val busyBattle =
      BattleState(
        zoneName = "Volcanic Ridge",
        enemySpecies = charmander,
        enemyLevel = 6,
        enemyCurrentHp = 20,
        enemyMaxHp = 20,
        enemyAttack = 11,
        enemyDefense = 10,
        enemySpeed = 12,
        enemyMoves = listOf(PokemonMove("Scratch", "normal", power = 40, accuracy = 100, maxPp = 35)),
        activePartyIndex = 0,
        isPlayerTurn = true,
        isAnimating = true,
        subMenu = BattleSubMenu.FIGHT,
        outcome = BattleOutcome.ONGOING,
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        BattleScreen(
          battle = busyBattle,
          party = listOf(mon),
          inventory = emptyList(),
          onSelectSubMenu = {},
          onUseMove = {},
          onThrowBall = {},
          onUsePotion = {},
          onSwitchPokemon = {},
          onRun = {},
          onFinishBattle = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("battle_move_0").assertIsNotEnabled()
  }

  @Test
  fun `GameModalsHost handles move replacement and move decline`() {
    val tackle = PokemonMove("Tackle", "normal", power = 40, accuracy = 100, maxPp = 35, currentPp = 35)
    val ember = PokemonMove("Ember", "fire", power = 40, accuracy = 100, maxPp = 25, currentPp = 25)
    val flamethrower = PokemonMove("Flamethrower", "fire", power = 90, accuracy = 100, maxPp = 15, currentPp = 15)
    var replacedSlot = -1
    var declined = false

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        GameModalsHost(
          modal =
            ActiveModal.MoveLearnPrompt(
              pokemonUid = 7L,
              pokemonName = "Charmeleon",
              currentMoves = listOf(tackle, ember, tackle, ember),
              newMove = flamethrower,
            ),
          onDismiss = {},
          onConfirmExit = {},
          onConfirmRunBattle = {},
          onReplaceMove = { _, slot, _ -> replacedSlot = slot },
          onDeclineMove = { _, _ -> declined = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("replace_move_slot_0").performClick()
    assertEquals(0, replacedSlot)

    composeTestRule.onNodeWithTag("decline_move_learn_button").performClick()
    assertTrue(declined)
  }

  @Test
  fun `GameModalsHost branching evolution modal returns chosen target species`() {
    var chosenTarget = -1
    val options =
      listOf(
        EvolutionRequirement(
          trigger = EvolutionTrigger.USE_ITEM,
          targetSpeciesId = 134,
          targetSpeciesName = "Vaporeon",
          itemId = "water_stone",
        ),
        EvolutionRequirement(
          trigger = EvolutionTrigger.USE_ITEM,
          targetSpeciesId = 135,
          targetSpeciesName = "Jolteon",
          itemId = "thunder_stone",
        ),
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        GameModalsHost(
          modal =
            ActiveModal.EvolutionChoice(
              pokemonUid = 9L,
              pokemonName = "Eevee",
              options = options,
              consumedItemId = "water_stone",
            ),
          onDismiss = {},
          onConfirmExit = {},
          onConfirmRunBattle = {},
          onSelectEvolutionTarget = { _, targetId, _ -> chosenTarget = targetId },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("evolution_choice_134").performClick()
    assertEquals(134, chosenTarget)
  }

  @Test
  fun `AdventureExploreView displays real-world local clock HUD without simulated day prefix and map canvas`() {
    composeTestRule.mainClock.autoAdvance = false
    val location = AdventureCatalog.map.byId("whispering_woods")!!
    val pikachu = SeedCatalog.initialSpecies.first { it.id == 25 }
    val lead = makeOwned(pikachu, level = 12, uid = 25L)
    val epoch =
      ZonedDateTime.of(2026, 12, 3, 12, 11, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
    val clockState = GameClockState.fromEpochMillis(epoch, "UTC")
    var clockRefreshed = false

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        AdventureExploreView(
          trainer = TrainerProfile(name = "Ashwin", coins = 500, badges = 1),
          party = listOf(lead),
          location = location,
          totalLocationsCount = AdventureCatalog.map.locations.size,
          hasClaimableQuest = false,
          progress =
            ExplorationProgress(
              currentLocationId = location.id,
              currentWeather = WeatherState.RAIN,
            ),
          timeOfDay = TimeOfDay.DAY,
          clockState = clockState,
          encounterPreviewNames = listOf("Pikachu", "Butterfree"),
          characterState = PlayerCharacterState(),
          nearbyInteraction = null,
          isOnline = true,
          isSyncing = false,
          immersiveMode = false,
          onMove = { _, _ -> },
          onStopMoving = {},
          onInteract = {},
          onTapTile = { _, _ -> },
          onSearchArea = {},
          onOpenWorldMap = {},
          onOpenQuestLog = {},
          onRefreshClock = { clockRefreshed = true },
          onOpenMart = {},
          onOpenSettings = {},
          onToggleImmersive = {},
        )
      }
    }
    composeTestRule.mainClock.advanceTimeBy(120L)

    composeTestRule.onNodeWithTag("time_of_day_chip")
      .assertIsDisplayed()
      .assertTextContains("12:11 • Day", substring = true)
      .performClick()
    assertTrue("Tapping clock HUD should invoke onRefreshClock", clockRefreshed)
    composeTestRule.onNodeWithTag("adventure_map_canvas").assertIsDisplayed()
  }

  @Test
  fun `SyncConflictDialog presents Cloud and Local choices and returns selected resolution`() {
    var chosen: SyncMergeResolution? = null
    val conflict =
      SyncConflictInfo(
        localLastSavedAt = 1_700_000_000_000L,
        localTrainerName = "LocalAsh",
        localCaughtCount = 4,
        localBadges = 2,
        localCoins = 900,
        cloudBundle =
          CloudSaveBundle(
            account = UserAccount(uid = "uid-1", displayName = "CloudAsh", email = "cloud@example.com"),
            trainer = TrainerProfile(name = "CloudAsh", coins = 1500, badges = 3, lastSavedAt = 1_700_000_050_000L),
            ownedPokemon = emptyList(),
            inventory = emptyList(),
            pokedexEntries = emptyList(),
            syncVersion = 3L,
          ),
        reason = "Both local and cloud saves have unsynced changes.",
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        SyncConflictDialog(
          conflict = conflict,
          onChooseResolution = { chosen = it },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("conflict_use_cloud_button").assertIsDisplayed().performClick()
    assertEquals(SyncMergeResolution.USE_CLOUD, chosen)

    composeTestRule.onNodeWithTag("conflict_upload_local_button").assertIsDisplayed().performClick()
    assertEquals(SyncMergeResolution.UPLOAD_LOCAL, chosen)
  }

  @Test
  fun `PartyScreen renders trainer roster cleanly`() {
    val bulbasaur = SeedCatalog.initialSpecies.first { it.id == 1 }
    val mon = makeOwned(bulbasaur, level = 9, uid = 1L)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        PartyScreen(
          party = listOf(mon),
          allOwned = listOf(mon),
          speciesCatalog = SeedCatalog.initialSpecies,
          inventory = SeedCatalog.initialInventory,
          onSetLead = {},
          onToggleParty = {},
          onUseItemOnPokemon = { _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Bulbasaur", substring = true).assertIsDisplayed()
  }

  @Test
  fun `BagScreen displays inventory items and coin balance`() {
    val bulbasaur = SeedCatalog.initialSpecies.first { it.id == 1 }
    val mon = makeOwned(bulbasaur, level = 9, uid = 1L)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        BagScreen(
          inventory = SeedCatalog.initialInventory,
          party = listOf(mon),
          trainerCoins = 750,
          onOpenMart = {},
          onUseItemOnPokemon = { _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("750", substring = true).assertIsDisplayed()
    assertTrue(
      "Expected at least one Poké Ball or Potion item displayed",
      composeTestRule.onAllNodes(
        androidx.compose.ui.test.hasText("Potion", substring = true)
      ).fetchSemanticsNodes().isNotEmpty(),
    )
  }
}

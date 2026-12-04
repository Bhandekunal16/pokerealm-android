package com.example

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.remote.PokemonApiParser
import com.example.data.remote.PokemonApiService
import com.example.data.repository.EvolutionItemUseResult
import com.example.data.repository.GameRepository
import com.example.data.repository.StarterStartOutcome
import com.example.domain.model.CloudJsonCodec
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.ui.viewmodel.ActiveModal
import com.example.ui.viewmodel.AppStage
import com.example.ui.viewmodel.GameViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.UUID
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase4ProgressionRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var repo: GameRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repo = GameRepository(db, PokemonApiService.create())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `starter selection persists Pikachu and Eevee, prevents unconfirmed overwrite, and rejects double submissions`() =
    runTest {
      val firstOutcome =
        repo.tryStartNewGameSafely(
          trainerName = "Gary",
          starterSpeciesId = 133, // Eevee
          explicitResetAuthorized = false,
        )
      assertTrue(firstOutcome is StarterStartOutcome.Started)
      val starter = repo.partyPokemon.first().first()
      assertEquals(133, starter.speciesId)
      assertTrue(starter.specialAttack > 0 && starter.specialDefense > 0)
      assertTrue(repo.trainerProfile.first()?.starterChosen == true)

      // Calling tryStartNewGameSafely without explicitResetAuthorized MUST NOT overwrite active save
      val blocked =
        repo.tryStartNewGameSafely(
          trainerName = "NewPlayer",
          starterSpeciesId = 25,
          explicitResetAuthorized = false,
        )
      assertTrue(blocked is StarterStartOutcome.Rejected)
      assertEquals("Gary", repo.trainerProfile.first()?.name)
      assertEquals(133, repo.partyPokemon.first().first().speciesId)

      // Concurrent explicit reset launches remain consistent
      val results =
        listOf(
          async { repo.tryStartNewGameSafely("Leaf", 25, explicitResetAuthorized = true) },
          async { repo.tryStartNewGameSafely("Leaf", 25, explicitResetAuthorized = true) },
        ).awaitAll()
      assertTrue(results.all { it is StarterStartOutcome.Started })
      assertEquals(1, repo.partyPokemon.first().size)
      assertEquals(25, repo.partyPokemon.first().first().speciesId)
    }

  @Test
  fun `level up queues fifth move replacement, updates Room, and syncs CloudJsonCodec`() =
    runTest {
      repo.startNewGame("Ashwin", starterSpeciesId = 4) // Charmander Lv.5 (Scratch, Ember)
      val initial = repo.partyPokemon.first().first()

      // Jump from Lv.5 -> Lv.15: auto-learns Quick Attack (Lv.6) + Flame Burst (Lv.10), queues Fire Fang (Lv.13)
      val expRes = repo.grantExpDetailed(initial.uid, gainedExp = 15_000)
      assertEquals(15, expRes.newLevel)
      assertEquals(4, expRes.updatedPokemon.moves.size)
      assertEquals(listOf("Fire Fang"), expRes.updatedPokemon.pendingMoves.map { it.name })

      // Decline keeps existing 4 moves
      val afterDecline = repo.declinePendingMove(initial.uid, "Fire Fang")
      assertNotNull(afterDecline)
      assertTrue(afterDecline!!.pendingMoves.isEmpty())
      assertEquals(4, afterDecline.moves.size)

      // Queue another pending move manually and replace slot 1 while preserving slot 0 PP
      val dragonClaw = PokemonMove("Dragon Claw", "dragon", 80, 100, 15, 15, "Physical", learnLevel = 22)
      val prepared =
        afterDecline.copy(
          moves = afterDecline.moves.mapIndexed { idx, m -> if (idx == 0) m.copy(currentPp = 12) else m },
          pendingMoves = listOf(dragonClaw),
        )
      repo.updateOwnedPokemon(prepared)

      val replaced = repo.learnOrReplaceMove(initial.uid, slotIndex = 1, newMove = dragonClaw)
      assertNotNull(replaced)
      assertEquals("Dragon Claw", replaced!!.moves[1].name)
      assertEquals(12, replaced.moves[0].currentPp)
      assertTrue(replaced.pendingMoves.isEmpty())

      // Verify CloudJsonCodec round-trips friendship, pendingMoves, and learnLevel cleanly
      val json = CloudJsonCodec.encodeOwnedPokemon(listOf(replaced.copy(friendship = 195, pendingMoves = listOf(dragonClaw))))
      val decoded = CloudJsonCodec.decodeOwnedPokemonStrict(json).getOrThrow().first()
      assertEquals(195, decoded.friendship)
      assertEquals(listOf("Dragon Claw"), decoded.pendingMoves.map { it.name })
      assertEquals(22, decoded.moves[1].learnLevel)
    }

  @Test
  fun `viewModel surfaces MoveLearnPrompt on pending move and clears cleanly on decline and replace`() {
    val dragonClaw = PokemonMove("Dragon Claw", "dragon", 80, 100, 15, 15, "Physical", learnLevel = 22)
    val flamethrower = PokemonMove("Flamethrower", "fire", 90, 100, 15, 15, "Special", learnLevel = 26)
    val app = ApplicationProvider.getApplicationContext<PokeRealmApp>()
    runBlocking {
      app.repository.startNewGame("Ashwin", starterSpeciesId = 4)
      val mon = app.repository.partyPokemon.first().first()
      app.repository.updateOwnedPokemon(mon.copy(pendingMoves = listOf(dragonClaw, flamethrower)))
    }
    val vm = GameViewModel(app)
    waitUntil(timeoutMs = 5_000L) { vm.party.value.firstOrNull()?.pendingMoves?.size == 2 }
    vm.continueAdventure()
    waitUntil(timeoutMs = 5_000L) { vm.activeModal.value is ActiveModal.MoveLearnPrompt }

    val firstPrompt = vm.activeModal.value as ActiveModal.MoveLearnPrompt
    assertEquals("Dragon Claw", firstPrompt.newMove.name)
    vm.declineMoveLearn(firstPrompt.pokemonUid, firstPrompt.newMove)
    waitUntil(timeoutMs = 5_000L) {
      val modal = vm.activeModal.value as? ActiveModal.MoveLearnPrompt
      modal?.newMove?.name == "Flamethrower"
    }

    val secondPrompt = vm.activeModal.value as ActiveModal.MoveLearnPrompt
    vm.confirmMoveReplacement(secondPrompt.pokemonUid, slotIndex = 0, newMove = secondPrompt.newMove)
    val deadline = System.currentTimeMillis() + 5_000L
    while (System.currentTimeMillis() < deadline) {
      pumpLooper(40)
      if (vm.activeModal.value == null && vm.party.value.firstOrNull()?.pendingMoves?.isEmpty() == true) break
      Thread.sleep(15)
    }
    val dbParty = runBlocking { app.repository.partyPokemon.first() }
    assertNull(
      "Expected activeModal to be null, got ${vm.activeModal.value}; banner=${vm.bannerMessage.value}; dbPending=${dbParty.firstOrNull()?.pendingMoves?.map { it.name }}; vmPending=${vm.party.value.firstOrNull()?.pendingMoves?.map { it.name }}",
      vm.activeModal.value,
    )
    assertEquals(
      "Expected pendingMoves to be empty",
      emptyList<String>(),
      vm.party.value.firstOrNull()?.pendingMoves?.map { it.name },
    )
    assertEquals("Flamethrower", vm.party.value.first().moves[0].name)
    runBlocking { app.repository.clearUserProgress() }
  }

  @Test
  fun `item trade and friendship evolutions validate targets before consuming items and support branching`() =
    runTest {
      repo.startNewGame("Ashwin", starterSpeciesId = 133) // Eevee
      val eevee = repo.partyPokemon.first().first()
      val fireStonesBefore = repo.inventory.first().first { it.itemId == "fire_stone" }.quantity

      // Wrong stone (thunder_stone on Charmander) rejects WITHOUT consuming thunder_stone
      val charmanderSpecies = SeedCatalog.initialSpecies.first { it.id == 4 }
      val (capturedChar, _) = repo.addCapturedPokemon(charmanderSpecies, 10, 25, "Ridge")
      val thunderBefore = repo.inventory.first().first { it.itemId == "thunder_stone" }.quantity
      val rejected = repo.useEvolutionItemOnPokemon("thunder_stone", capturedChar.uid)
      assertTrue(rejected is EvolutionItemUseResult.Rejected)
      assertEquals(thunderBefore, repo.inventory.first().first { it.itemId == "thunder_stone" }.quantity)

      // Fire Stone on Eevee evolves into Flareon (#136) and consumes 1 Fire Stone
      val evolvedFlareon = repo.useEvolutionItemOnPokemon("fire_stone", eevee.uid)
      assertTrue(evolvedFlareon is EvolutionItemUseResult.Evolved)
      assertEquals(136, (evolvedFlareon as EvolutionItemUseResult.Evolved).targetSpecies.id)
      assertEquals(fireStonesBefore - 1, repo.inventory.first().first { it.itemId == "fire_stone" }.quantity)
      assertTrue(repo.pokedexEntries.first()[136]?.caught == true)

      // Linking Cord evolves Haunter (#93) into Gengar (#94)
      val haunterSpecies = SeedCatalog.initialSpecies.first { it.id == 93 }
      val (haunter, _) = repo.addCapturedPokemon(haunterSpecies, 28, 60, "Mystic Ruins")
      val gengarRes = repo.useEvolutionItemOnPokemon("linking_cord", haunter.uid)
      assertTrue(gengarRes is EvolutionItemUseResult.Evolved)
      assertEquals(94, (gengarRes as EvolutionItemUseResult.Evolved).targetSpecies.id)

      // High-friendship Eevee gets branching evolution choice (Espeon #196 vs Umbreon #197)
      val (eevee2, _) = repo.addCapturedPokemon(SeedCatalog.initialSpecies.first { it.id == 133 }, 12, 35, "Lab")
      repo.updateOwnedPokemon(eevee2.copy(friendship = 180))
      val expBranch = repo.grantExpDetailed(eevee2.uid, gainedExp = 50)
      assertNull(expBranch.evolvedTo)
      assertEquals(setOf(196, 197), expBranch.branchingEvolutions.map { it.targetSpeciesId }.toSet())
      val choseUmbreon = repo.evolvePokemonWithTarget(eevee2.uid, targetSpeciesId = 197, consumedItemId = null)
      assertTrue(choseUmbreon is EvolutionItemUseResult.Evolved)
      assertEquals(197, (choseUmbreon as EvolutionItemUseResult.Evolved).targetSpecies.id)
    }

  @Test
  fun `viewModel blocks unconfirmed new game overwrite and requires confirmation modal`() {
    val app = ApplicationProvider.getApplicationContext<PokeRealmApp>()
    runBlocking { app.repository.startNewGame("Ashwin", starterSpeciesId = 1) }
    val vm = GameViewModel(app)
    waitUntil { vm.hasSavedGame.value }

    // Calling goToStarterSelect while active save exists opens NewAdventureResetConfirm instead of wiping
    vm.goToStarterSelect()
    waitUntil { vm.activeModal.value is ActiveModal.NewAdventureResetConfirm }
    assertEquals(AppStage.SPLASH, vm.appStage.value)

    // Direct call to startNewAdventure without explicit reset confirmation is blocked
    vm.startNewAdventure("Hacker", starterSpeciesId = 4)
    waitUntil { !vm.isStartingAdventure.value }
    assertEquals(1, vm.party.value.first().speciesId)
    assertEquals("Ashwin", vm.trainerProfile.value?.name)

    // Confirming reset opens STARTER_SELECT and permits starting a fresh adventure with Eevee
    vm.confirmResetAdventureForStarter()
    assertEquals(AppStage.STARTER_SELECT, vm.appStage.value)
    vm.startNewAdventure("EeveeFan", starterSpeciesId = 133)
    waitUntil { vm.appStage.value == AppStage.PLAYING && vm.party.value.firstOrNull()?.speciesId == 133 }
    assertEquals("EeveeFan", vm.trainerProfile.value?.name)
    runBlocking { app.repository.clearUserProgress() }
  }

  @Test
  fun `apiParser parses learnLevel from version_group_details and PlayablePokemonMapper scales all six stats`() {
    val json =
      """
      {
        "id": 25,
        "name": "pikachu",
        "stats": [
          {"base_stat": 35, "stat": {"name": "hp"}},
          {"base_stat": 55, "stat": {"name": "attack"}},
          {"base_stat": 40, "stat": {"name": "defense"}},
          {"base_stat": 50, "stat": {"name": "special-attack"}},
          {"base_stat": 50, "stat": {"name": "special-defense"}},
          {"base_stat": 90, "stat": {"name": "speed"}}
        ],
        "moves": [
          {
            "move": {"name": "thunderbolt"},
            "version_group_details": [
              {"level_learned_at": 26, "move_learn_method": {"name": "level-up"}}
            ]
          },
          {
            "move": {"name": "thunder-shock"},
            "version_group_details": [
              {"level_learned_at": 1, "move_learn_method": {"name": "level-up"}}
            ]
          },
          {
            "move": {"name": "iron-tail"},
            "version_group_details": [
              {"level_learned_at": 0, "move_learn_method": {"name": "machine"}}
            ]
          }
        ]
      }
      """.trimIndent()
    val parsed = PokemonApiParser.parsePokemonDetail(json)!!
    assertEquals(50, parsed.baseSpecialAttack)
    assertEquals(50, parsed.baseSpecialDefense)
    assertEquals("Thunder Shock", parsed.learnableMoves[0].name)
    assertEquals(1, parsed.learnableMoves[0].learnLevel)
    assertEquals("Thunderbolt", parsed.learnableMoves[1].name)
    assertEquals(26, parsed.learnableMoves[1].learnLevel)

    val lv26 = PlayablePokemonMapper.toOwnedPokemon(parsed, level = 26, inParty = true, slot = 0, biome = "Forest")
    assertTrue(lv26.maxHp > 0 && lv26.attack > 0 && lv26.defense > 0)
    assertTrue(lv26.specialAttack > 0 && lv26.specialDefense > 0 && lv26.speed > 0)
    assertTrue(lv26.moves.any { it.name == "Thunderbolt" })
  }

  @Test
  fun `room migration 5 to 6 preserves v5 data and populates friendship pendingMoves evolutions and starterChosen`() {
    val dbName = "migration_v5_v6_${UUID.randomUUID()}.db"
    val helper: SupportSQLiteOpenHelper =
      FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(dbName)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(5) {
              override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `pokemon_species` (
                    `id` INTEGER NOT NULL, `name` TEXT NOT NULL, `primaryType` TEXT,
                    `secondaryType` TEXT, `baseHp` INTEGER, `baseAttack` INTEGER,
                    `baseDefense` INTEGER, `baseSpecialAttack` INTEGER,
                    `baseSpecialDefense` INTEGER, `baseSpeed` INTEGER,
                    `height` INTEGER, `weight` INTEGER, `spriteUrl` TEXT,
                    `artworkUrl` TEXT, `baseExp` INTEGER, `catchRate` INTEGER,
                    `evolvesToId` INTEGER, `evolvesToName` TEXT, `evolveLevel` INTEGER,
                    `abilityName` TEXT, `abilityDescription` TEXT NOT NULL,
                    `abilitiesJson` TEXT NOT NULL, `description` TEXT,
                    `movesJson` TEXT NOT NULL, `isCatalogSynced` INTEGER NOT NULL,
                    `isDetailSynced` INTEGER NOT NULL, `catalogOrder` INTEGER NOT NULL,
                    `lastUpdated` INTEGER NOT NULL, PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_species_name` ON `pokemon_species` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_species_primaryType` ON `pokemon_species` (`primaryType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_species_secondaryType` ON `pokemon_species` (`secondaryType`)")
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `catalog_sync_meta` (
                    `id` INTEGER NOT NULL, `totalApiCount` INTEGER NOT NULL,
                    `syncedListCount` INTEGER NOT NULL, `typesSynced` INTEGER NOT NULL,
                    `typesSyncedCount` INTEGER NOT NULL, `detailedCount` INTEGER NOT NULL,
                    `lastFullSyncAt` INTEGER NOT NULL, `lastError` TEXT, PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `moves_cache` (
                    `name` TEXT NOT NULL, `type` TEXT NOT NULL, `power` INTEGER NOT NULL,
                    `accuracy` INTEGER NOT NULL, `pp` INTEGER NOT NULL, `category` TEXT NOT NULL,
                    `description` TEXT NOT NULL, `lastUpdated` INTEGER NOT NULL, PRIMARY KEY(`name`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `abilities_cache` (
                    `name` TEXT NOT NULL, `description` TEXT NOT NULL,
                    `lastUpdated` INTEGER NOT NULL, PRIMARY KEY(`name`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `owned_pokemon` (
                    `uid` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `speciesId` INTEGER NOT NULL,
                    `speciesName` TEXT NOT NULL, `nickname` TEXT, `level` INTEGER NOT NULL,
                    `exp` INTEGER NOT NULL, `currentHp` INTEGER NOT NULL, `maxHp` INTEGER NOT NULL,
                    `attack` INTEGER NOT NULL, `defense` INTEGER NOT NULL,
                    `specialAttack` INTEGER NOT NULL DEFAULT 0,
                    `specialDefense` INTEGER NOT NULL DEFAULT 0,
                    `speed` INTEGER NOT NULL,
                    `statusCondition` TEXT NOT NULL DEFAULT 'NONE',
                    `primaryType` TEXT NOT NULL, `secondaryType` TEXT, `spriteUrl` TEXT NOT NULL,
                    `artworkUrl` TEXT NOT NULL, `abilityName` TEXT NOT NULL, `movesJson` TEXT NOT NULL,
                    `isInParty` INTEGER NOT NULL, `partySlot` INTEGER NOT NULL,
                    `caughtBiome` TEXT NOT NULL, `caughtAt` INTEGER NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `inventory_items` (
                    `itemId` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL,
                    `quantity` INTEGER NOT NULL, `description` TEXT NOT NULL,
                    `price` INTEGER NOT NULL, `power` INTEGER NOT NULL, PRIMARY KEY(`itemId`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `trainer_profile` (
                    `id` INTEGER NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `coins` INTEGER NOT NULL,
                    `badges` INTEGER NOT NULL, `stepsWalked` INTEGER NOT NULL, `battlesWon` INTEGER NOT NULL,
                    `pokemonCaught` INTEGER NOT NULL, `currentZoneId` TEXT NOT NULL,
                    `playerX` INTEGER NOT NULL, `playerY` INTEGER NOT NULL, `achievementsJson` TEXT NOT NULL,
                    `lastSavedAt` INTEGER NOT NULL,
                    `unlockedRegionIdsCsv` TEXT NOT NULL DEFAULT 'verdant_meadow',
                    `completedRegionIdsCsv` TEXT NOT NULL DEFAULT '',
                    `defeatedBossIdsCsv` TEXT NOT NULL DEFAULT '',
                    `earnedBadgeIdsCsv` TEXT NOT NULL DEFAULT ''
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `pokedex_entries` (
                    `speciesId` INTEGER NOT NULL, `seen` INTEGER NOT NULL, `caught` INTEGER NOT NULL,
                    `firstSeenAt` INTEGER NOT NULL, `caughtAt` INTEGER, PRIMARY KEY(`speciesId`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `adventure_progress` (
                    `id` INTEGER NOT NULL, `currentLocationId` TEXT NOT NULL,
                    `playerX` INTEGER NOT NULL, `playerY` INTEGER NOT NULL,
                    `currentWeather` TEXT NOT NULL, `activeCheckpointLocationId` TEXT,
                    `activeCheckpointX` INTEGER, `activeCheckpointY` INTEGER,
                    `stepsInAdventure` INTEGER NOT NULL, `eventsTriggeredCount` INTEGER NOT NULL,
                    `lastUpdatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `discovered_locations` (
                    `locationId` TEXT NOT NULL, `discovered` INTEGER NOT NULL,
                    `unlocked` INTEGER NOT NULL, `bossDefeated` INTEGER NOT NULL,
                    `discoveredAt` INTEGER, PRIMARY KEY(`locationId`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `adventure_puzzles` (
                    `puzzleId` TEXT NOT NULL, `locationId` TEXT NOT NULL,
                    `solvedAt` INTEGER NOT NULL, PRIMARY KEY(`puzzleId`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `adventure_treasures` (
                    `treasureId` TEXT NOT NULL, `locationId` TEXT NOT NULL,
                    `grantedKeyId` TEXT, `collectedAt` INTEGER NOT NULL, PRIMARY KEY(`treasureId`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `adventure_quests` (
                    `questId` TEXT NOT NULL, `status` TEXT NOT NULL,
                    `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`questId`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `adventure_legendaries` (
                    `speciesId` INTEGER NOT NULL, `locationId` TEXT NOT NULL,
                    `caughtAt` INTEGER NOT NULL, PRIMARY KEY(`speciesId`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  INSERT INTO `owned_pokemon` VALUES (
                    1, 25, 'pikachu', 'Sparky', 18, 220, 48, 48, 30, 24, 28, 28, 45,
                    'NONE', 'electric', NULL, '', '', 'Static', '[]', 1, 0, 'Verdant Meadow', 5000
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  INSERT INTO `trainer_profile` VALUES (
                    1, 'LegacyTrainer', 700, 1, 80, 5, 3, 'verdant_meadow', 4, 4, '[]', 5000,
                    'verdant_meadow,sapphire_coast', 'verdant_meadow', 'verdant_meadow', 'badge_verdant_meadow'
                  )
                  """.trimIndent()
                )
              }

              override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
          )
          .build()
      )
    helper.writableDatabase.close()

    val migratedDb =
      Room.databaseBuilder(context, PokeRealmDatabase::class.java, dbName)
        .addMigrations(
          PokeRealmDatabase.MIGRATION_1_2,
          PokeRealmDatabase.MIGRATION_2_3,
          PokeRealmDatabase.MIGRATION_3_4,
          PokeRealmDatabase.MIGRATION_4_5,
          PokeRealmDatabase.MIGRATION_5_6,
          PokeRealmDatabase.MIGRATION_6_7,
        )
        .allowMainThreadQueries()
        .build()

    runTest {
      val mon = migratedDb.ownedPokemonDao().getAllOwnedOnce().firstOrNull()?.toDomain()
      assertNotNull(mon)
      assertEquals("Sparky", mon?.displayName)
      assertEquals(70, mon?.friendship)
      assertTrue(mon?.pendingMoves?.isEmpty() == true)

      val trainer = migratedDb.trainerDao().getTrainerOnce()?.toDomain()
      assertNotNull(trainer)
      assertEquals("LegacyTrainer", trainer?.name)
      assertTrue(trainer?.starterChosen == true)
    }
    migratedDb.close()
    context.deleteDatabase(dbName)
  }

  private fun pumpLooper(ms: Long) {
    shadowOf(Looper.getMainLooper()).idleFor(ms, TimeUnit.MILLISECONDS)
  }

  private fun waitUntil(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
      shadowOf(Looper.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS)
      if (predicate()) return
      Thread.sleep(15)
    }
    shadowOf(Looper.getMainLooper()).idle()
    assertTrue("Condition was not met within ${timeoutMs}ms", predicate())
  }
}

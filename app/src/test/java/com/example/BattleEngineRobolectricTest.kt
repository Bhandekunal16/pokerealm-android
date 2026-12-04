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
import com.example.data.remote.PokemonApiService
import com.example.data.repository.GameRepository
import com.example.domain.battle.StatusCondition
import com.example.domain.battle.TrainerBattleManager
import com.example.domain.model.BattleOutcome
import com.example.domain.model.CloudJsonCodec
import com.example.domain.model.MoveJsonCodec
import com.example.domain.model.PokemonMove
import com.example.ui.viewmodel.GameViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BattleEngineRobolectricTest {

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
  fun `room migration 4 to 5 preserves owned pokemon and backfills spAtk spDef and status`() {
    val dbName = "test_migration_4_to_5.db"
    context.deleteDatabase(dbName)

    val helper =
      FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(dbName)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(4) {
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
                    `uid` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `speciesId` INTEGER NOT NULL,
                    `speciesName` TEXT NOT NULL,
                    `nickname` TEXT,
                    `level` INTEGER NOT NULL,
                    `exp` INTEGER NOT NULL,
                    `currentHp` INTEGER NOT NULL,
                    `maxHp` INTEGER NOT NULL,
                    `attack` INTEGER NOT NULL,
                    `defense` INTEGER NOT NULL,
                    `speed` INTEGER NOT NULL,
                    `primaryType` TEXT NOT NULL,
                    `secondaryType` TEXT,
                    `spriteUrl` TEXT NOT NULL,
                    `artworkUrl` TEXT NOT NULL,
                    `abilityName` TEXT NOT NULL,
                    `movesJson` TEXT NOT NULL,
                    `isInParty` INTEGER NOT NULL,
                    `partySlot` INTEGER NOT NULL,
                    `caughtBiome` TEXT NOT NULL,
                    `caughtAt` INTEGER NOT NULL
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
                    `id` INTEGER NOT NULL PRIMARY KEY,
                    `name` TEXT NOT NULL,
                    `coins` INTEGER NOT NULL,
                    `badges` INTEGER NOT NULL,
                    `stepsWalked` INTEGER NOT NULL,
                    `battlesWon` INTEGER NOT NULL,
                    `pokemonCaught` INTEGER NOT NULL,
                    `currentZoneId` TEXT NOT NULL,
                    `playerX` INTEGER NOT NULL,
                    `playerY` INTEGER NOT NULL,
                    `achievementsJson` TEXT NOT NULL,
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
                    10, 6, 'charizard', NULL, 24, 100, 95, 95, 62, 58, 72,
                    'fire', 'flying', '', '', 'Blaze', '[]', 1, 0, 'Ember Ridge', 5000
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
      val owned = migratedDb.ownedPokemonDao().getAllOwnedOnce().firstOrNull()?.toDomain()
      assertNotNull(owned)
      assertEquals("charizard", owned?.speciesName)
      assertEquals(62, owned?.specialAttack)
      assertEquals(58, owned?.specialDefense)
      assertEquals(StatusCondition.NONE, owned?.statusCondition)
    }
    migratedDb.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `cloud codec and move codec preserve spAtk spDef status and move metadata safely`() = runTest {
    repo.ensureSeeded()
    repo.startNewGame("Ashwin", starterSpeciesId = 4)
    val starter = repo.partyPokemon.first().first()
    val modified =
      starter.copy(
        specialAttack = 99,
        specialDefense = 84,
        statusCondition = StatusCondition.BURN,
        moves =
          listOf(
            PokemonMove(
              name = "Ember",
              type = "fire",
              power = 40,
              accuracy = 100,
              maxPp = 25,
              currentPp = 19,
              category = "Special",
              priority = 0,
              inflictedStatus = StatusCondition.BURN,
              statusChancePercent = 10,
              neverMisses = false,
            ),
            PokemonMove(
              name = "Swift",
              type = "normal",
              power = 60,
              accuracy = 100,
              maxPp = 20,
              currentPp = 20,
              category = "Special",
              neverMisses = true,
            ),
          ),
      )

    val json = CloudJsonCodec.encodeOwnedPokemon(listOf(modified))
    val decoded = CloudJsonCodec.decodeOwnedPokemonStrict(json).getOrThrow()
    assertEquals(1, decoded.size)
    assertEquals(99, decoded[0].specialAttack)
    assertEquals(84, decoded[0].specialDefense)
    assertEquals(StatusCondition.BURN, decoded[0].statusCondition)
    assertEquals(19, decoded[0].moves[0].currentPp)
    assertEquals(StatusCondition.BURN, decoded[0].moves[0].inflictedStatus)
    assertEquals(10, decoded[0].moves[0].statusChancePercent)
    assertTrue(decoded[0].moves[1].neverMisses)

    // MoveJsonCodec clamps out-of-range PP values
    val rawBadMoves = """[{"name":"Tackle","type":"normal","power":40,"accuracy":100,"maxPp":10,"currentPp":50}]"""
    val clamped = MoveJsonCodec.decodeMoves(rawBadMoves)
    assertEquals(10, clamped.first().currentPp)

    // healParty clears active status and restores full HP & PP
    repo.updateOwnedPokemon(modified.copy(currentHp = 12))
    repo.healParty()
    val healed = repo.partyPokemon.first().first()
    assertEquals(healed.maxHp, healed.currentHp)
    assertEquals(StatusCondition.NONE, healed.statusCondition)
    assertEquals(25, healed.moves.first().currentPp)
  }

  @Test
  fun `trainer battle manager builds multi-pokemon boss teams for all regions`() = runTest {
    repo.ensureSeeded()
    val ember = SeedCatalog.zoneById("ember_ridge")
    val roster = TrainerBattleManager.buildClassicBossRoster(ember) { id -> repo.getSpecies(id) }
    assertEquals(3, roster.size)
    assertEquals("graveler", roster[0].species.name)
    assertEquals("arcanine", roster[1].species.name)
    assertEquals("charizard", roster[2].species.name)
    assertTrue(roster.all { it.specialAttack > 0 && it.specialDefense > 0 })
  }

  @Test
  fun `viewModel battle persists PP decrement and lets wild escape end battle`() {
    val app = ApplicationProvider.getApplicationContext<PokeRealmApp>()
    runBlocking { app.repository.startNewGame("Ashwin", starterSpeciesId = 4) }
    val vm = GameViewModel(app)
    waitUntil { vm.party.value.isNotEmpty() }

    val initialPp = vm.party.value.first().moves.first().currentPp
    val meadow = SeedCatalog.zoneById("verdant_meadow")
    vm.triggerWildEncounter(meadow)
    waitUntil(timeoutMs = 5_000L) { vm.battleState.value != null }

    // Execute move 0 and await both turn resolution and Room party Flow update
    vm.useMove(0)
    waitUntil(timeoutMs = 5_000L) {
      val st = vm.battleState.value
      val currentPp = vm.party.value.firstOrNull()?.moves?.firstOrNull()?.currentPp
      st != null && currentPp == initialPp - 1
    }

    val updatedPp = vm.party.value.first().moves.first().currentPp
    assertEquals(initialPp - 1, updatedPp)

    var escapeTries = 0
    while (vm.battleState.value?.outcome == BattleOutcome.ONGOING && escapeTries < 5) {
      escapeTries++
      vm.attemptRunBattle()
      shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS)
      Thread.sleep(60)
    }
    if (vm.battleState.value != null) {
      vm.closeBattle()
    }
    waitUntil(timeoutMs = 5_000L) { vm.battleState.value == null }
    runBlocking { app.repository.clearUserProgress() }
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

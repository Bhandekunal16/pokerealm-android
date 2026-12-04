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
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BossChallengeDecision
import com.example.domain.model.ClassicStoryCatalog
import com.example.domain.model.RegionEntryDecision
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TrainerProfile
import com.example.ui.viewmodel.GameViewModel
import com.example.world.FacingDirection
import com.example.world.InteractionKind
import com.example.world.WorldInteractionManager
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
class ClassicStoryProgressionRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var repo: GameRepository
  private var localChangeNotifications = 0

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    localChangeNotifications = 0
    repo =
      GameRepository(
        db = db,
        api = PokemonApiService.create(),
        onLocalProgressChanged = { localChangeNotifications++ },
      )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `domain progression unlocks regions strictly sequentially and preserves completed access`() {
    val fresh = TrainerProfile(name = "Red", badges = 0)
    val initialStates = StoryProgressionEngine.buildRegionProgressStates(fresh, SeedCatalog.zones)
    assertEquals(4, initialStates.size)

    assertTrue(initialStates[0].isUnlocked)
    assertFalse(initialStates[0].isCompleted)
    assertNull(initialStates[0].unlockRequirementLabel)

    assertFalse(initialStates[1].isUnlocked)
    assertTrue(initialStates[1].unlockRequirementLabel?.contains("Ace Trainer Leo") == true)
    assertFalse(initialStates[2].isUnlocked)
    assertFalse(initialStates[3].isUnlocked)

    assertTrue(
      StoryProgressionEngine.evaluateZoneEntry(fresh, "sapphire_coast", SeedCatalog.zones)
        is RegionEntryDecision.Locked
    )
    assertTrue(
      StoryProgressionEngine.evaluateZoneEntry(fresh, "mystic_ruins", SeedCatalog.zones)
        is RegionEntryDecision.Locked
    )
    assertTrue(
      StoryProgressionEngine.evaluateZoneEntry(fresh, "ember_ridge", SeedCatalog.zones)
        is RegionEntryDecision.Locked
    )

    // Clear Verdant Meadow -> unlocks Sapphire Coast only
    val v1 = StoryProgressionEngine.applyBossVictory(fresh, "verdant_meadow", baseCoinsEarned = 224)
    assertTrue(v1.wasFirstTimeClear)
    assertEquals("badge_verdant_meadow", v1.newlyAwardedBadgeId)
    assertEquals("sapphire_coast", v1.newlyUnlockedRegionId)
    assertEquals(1, v1.updatedProfile.badges)
    assertTrue("sapphire_coast" in v1.updatedProfile.unlockedRegionIds)
    assertFalse("mystic_ruins" in v1.updatedProfile.unlockedRegionIds)
    assertTrue(
      StoryProgressionEngine.evaluateZoneEntry(v1.updatedProfile, "verdant_meadow", SeedCatalog.zones)
        is RegionEntryDecision.Allowed
    )
    assertTrue(
      StoryProgressionEngine.evaluateZoneEntry(v1.updatedProfile, "sapphire_coast", SeedCatalog.zones)
        is RegionEntryDecision.Allowed
    )

    // Clear Sapphire Coast -> unlocks Mystic Ruins
    val v2 = StoryProgressionEngine.applyBossVictory(v1.updatedProfile, "sapphire_coast", baseCoinsEarned = 364)
    assertTrue(v2.wasFirstTimeClear)
    assertEquals("mystic_ruins", v2.newlyUnlockedRegionId)
    assertEquals(2, v2.updatedProfile.badges)
    assertFalse("ember_ridge" in v2.updatedProfile.unlockedRegionIds)

    // Clear Mystic Ruins -> unlocks Ember Ridge
    val v3 = StoryProgressionEngine.applyBossVictory(v2.updatedProfile, "mystic_ruins", baseCoinsEarned = 504)
    assertTrue(v3.wasFirstTimeClear)
    assertEquals("ember_ridge", v3.newlyUnlockedRegionId)
    assertEquals(3, v3.updatedProfile.badges)

    // Clear Ember Ridge -> all 4 completed and still accessible
    val v4 = StoryProgressionEngine.applyBossVictory(v3.updatedProfile, "ember_ridge", baseCoinsEarned = 672)
    assertTrue(v4.wasFirstTimeClear)
    assertNull(v4.newlyUnlockedRegionId)
    assertEquals(4, v4.updatedProfile.badges)
    assertEquals(
      ClassicStoryCatalog.orderedRegions.map { it.regionId }.toSet(),
      v4.updatedProfile.completedRegionIds,
    )
    ClassicStoryCatalog.orderedRegions.forEach { meta ->
      assertTrue(
        StoryProgressionEngine.evaluateZoneEntry(v4.updatedProfile, meta.regionId, SeedCatalog.zones)
          is RegionEntryDecision.Allowed
      )
    }
  }

  @Test
  fun `reconcile blocks skipped region corruption and upgrades legacy badge counts`() {
    val corrupted =
      TrainerProfile(
        name = "Glitch",
        badges = 0,
        currentZoneId = "ember_ridge",
        unlockedRegionIds = setOf("verdant_meadow", "ember_ridge"),
        completedRegionIds = emptySet(),
      )
    val fixed = StoryProgressionEngine.reconcile(corrupted)
    assertEquals(setOf("verdant_meadow"), fixed.unlockedRegionIds)
    assertEquals("verdant_meadow", StoryProgressionEngine.resolveSafeCurrentZoneId(fixed, SeedCatalog.zones))

    val legacyWithTwoBadges = TrainerProfile(name = "Veteran", badges = 2)
    val reconciledLegacy = StoryProgressionEngine.reconcile(legacyWithTwoBadges)
    assertEquals(
      setOf("verdant_meadow", "sapphire_coast", "mystic_ruins"),
      reconciledLegacy.unlockedRegionIds,
    )
    assertEquals(setOf("verdant_meadow", "sapphire_coast"), reconciledLegacy.completedRegionIds)
    assertEquals(setOf("badge_verdant_meadow", "badge_sapphire_coast"), reconciledLegacy.earnedBadgeIds)
    assertEquals(2, reconciledLegacy.badges)
  }

  @Test
  fun `repository gates locked regions and keeps boss badge awarding idempotent`() = runTest {
    repo.startNewGame("Ashwin", starterSpeciesId = 4)
    val notificationsBeforeBoss = localChangeNotifications

    // Direct repository attempt to enter locked region fails without mutating currentZoneId
    val lockedSwitch = repo.switchClassicRegion("sapphire_coast", spawnX = 1, spawnY = 4, addSteps = 1)
    assertTrue(lockedSwitch is RegionEntryDecision.Locked)
    repo.saveTrainerPosition("ember_ridge", x = 3, y = 3, addSteps = 1)

    val trainerAfterBlocked = repo.trainerProfile.first()!!
    assertEquals("verdant_meadow", trainerAfterBlocked.currentZoneId)
    val startingCoins = trainerAfterBlocked.coins

    // First Verdant Meadow boss victory awards 1 badge + base + bonus coins and unlocks Sapphire Coast
    val firstVictory = repo.recordClassicBossVictory("verdant_meadow", baseCoinsEarned = 224)
    assertNotNull(firstVictory)
    assertTrue(firstVictory!!.wasFirstTimeClear)
    assertEquals("Meadow Badge", firstVictory.newlyAwardedBadgeName)
    assertEquals("sapphire_coast", firstVictory.newlyUnlockedRegionId)
    assertTrue(localChangeNotifications > notificationsBeforeBoss)

    val afterFirstVictory = repo.trainerProfile.first()!!
    assertEquals(1, afterFirstVictory.badges)
    assertEquals(setOf("badge_verdant_meadow"), afterFirstVictory.earnedBadgeIds)
    assertEquals(setOf("verdant_meadow"), afterFirstVictory.defeatedBossIds)
    assertEquals(startingCoins + 224 + 150, afterFirstVictory.coins)
    assertTrue("sapphire_coast" in afterFirstVictory.unlockedRegionIds)

    // Duplicate boss victory call must NOT award extra badges, coins, or battle wins
    val duplicateVictory = repo.recordClassicBossVictory("verdant_meadow", baseCoinsEarned = 224)
    assertNotNull(duplicateVictory)
    assertFalse(duplicateVictory!!.wasFirstTimeClear)
    assertEquals(0, duplicateVictory.bonusCoinsAwarded)
    val afterDuplicate = repo.trainerProfile.first()!!
    assertEquals(afterFirstVictory.badges, afterDuplicate.badges)
    assertEquals(afterFirstVictory.coins, afterDuplicate.coins)
    assertEquals(afterFirstVictory.battlesWon, afterDuplicate.battlesWon)

    // Locked region boss cannot be cleared out of order
    val lockedBossVictory = repo.recordClassicBossVictory("mystic_ruins", baseCoinsEarned = 500)
    assertNotNull(lockedBossVictory)
    assertFalse(lockedBossVictory!!.wasFirstTimeClear)
    assertEquals(1, repo.trainerProfile.first()!!.badges)

    // Regular battle win grants coins without inflating badges
    repo.recordBattleWin(coinsEarned = 60, isBoss = false)
    val afterWildWin = repo.trainerProfile.first()!!
    assertEquals(1, afterWildWin.badges)
    assertEquals(afterFirstVictory.coins + 60, afterWildWin.coins)

    // Unlocked Sapphire Coast can now be entered
    val allowedSwitch = repo.switchClassicRegion("sapphire_coast", spawnX = 1, spawnY = 4, addSteps = 1)
    assertTrue(allowedSwitch is RegionEntryDecision.Allowed)
    assertEquals("sapphire_coast", repo.trainerProfile.first()!!.currentZoneId)
  }

  @Test
  fun `snapshot export and restore preserves region unlock and badge progression`() = runTest {
    repo.startNewGame("Ashwin", starterSpeciesId = 1)
    repo.recordClassicBossVictory("verdant_meadow", baseCoinsEarned = 224)
    val snapshot = repo.getFullLocalSnapshot()
    assertNotNull(snapshot)

    repo.clearUserProgress()
    assertFalse(repo.hasActiveSave())

    repo.restoreFromSnapshot(snapshot!!)
    val restored = repo.trainerProfile.first()!!
    assertEquals(1, restored.badges)
    assertEquals(setOf("verdant_meadow", "sapphire_coast"), restored.unlockedRegionIds)
    assertEquals(setOf("verdant_meadow"), restored.completedRegionIds)
    assertEquals(setOf("verdant_meadow"), restored.defeatedBossIds)
    assertEquals(setOf("badge_verdant_meadow"), restored.earnedBadgeIds)
  }

  @Test
  fun `room migration 3 to 4 preserves data and reconciles existing badge counts`() {
    val dbName = "migration_v3_v4_${UUID.randomUUID()}.db"
    val helper: SupportSQLiteOpenHelper =
      FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(dbName)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(3) {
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
                    `attack` INTEGER NOT NULL, `defense` INTEGER NOT NULL, `speed` INTEGER NOT NULL,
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
                    `id` INTEGER NOT NULL, `name` TEXT NOT NULL, `coins` INTEGER NOT NULL,
                    `badges` INTEGER NOT NULL, `stepsWalked` INTEGER NOT NULL,
                    `battlesWon` INTEGER NOT NULL, `pokemonCaught` INTEGER NOT NULL,
                    `currentZoneId` TEXT NOT NULL, `playerX` INTEGER NOT NULL,
                    `playerY` INTEGER NOT NULL, `achievementsJson` TEXT NOT NULL,
                    `lastSavedAt` INTEGER NOT NULL, PRIMARY KEY(`id`)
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
                  INSERT INTO `trainer_profile` VALUES (
                    1, 'AshwinLegacy', 1200, 3, 420, 19, 8, 'ember_ridge', 4, 4, '[]', 5000
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  INSERT INTO `inventory_items` VALUES (
                    'poke_ball', 'Poké Ball', 'BALL', 14, 'Standard ball', 100, 1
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
      val trainer = migratedDb.trainerDao().getTrainerOnce()?.toDomain()
      assertNotNull(trainer)
      assertEquals("AshwinLegacy", trainer?.name)
      assertEquals(1200, trainer?.coins)
      assertEquals(3, trainer?.badges)
      assertEquals(
        setOf("verdant_meadow", "sapphire_coast", "mystic_ruins", "ember_ridge"),
        trainer?.unlockedRegionIds,
      )
      assertEquals(
        setOf("verdant_meadow", "sapphire_coast", "mystic_ruins"),
        trainer?.completedRegionIds,
      )
      assertEquals(
        setOf("verdant_meadow", "sapphire_coast", "mystic_ruins"),
        trainer?.defeatedBossIds,
      )
      assertEquals(
        setOf("badge_verdant_meadow", "badge_sapphire_coast", "badge_mystic_ruins"),
        trainer?.earnedBadgeIds,
      )

      val balls = migratedDb.inventoryDao().getItem("poke_ball")
      assertEquals(14, balls?.quantity)
    }
    migratedDb.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `world interaction manager reflects boss defeated and portal lock status`() {
    val verdant = SeedCatalog.zoneById("verdant_meadow")
    // Rival is at (3, 6); player standing at (3, 7) facing UP
    val bossPromptBefore =
      WorldInteractionManager.findNearbyInteraction(
        zone = verdant,
        playerX = 3,
        playerY = 7,
        facing = FacingDirection.UP,
        isBossDefeated = false,
      )
    assertEquals(InteractionKind.RIVAL, bossPromptBefore?.kind)
    assertTrue(bossPromptBefore?.label?.contains("Battle") == true)

    val bossPromptAfter =
      WorldInteractionManager.findNearbyInteraction(
        zone = verdant,
        playerX = 3,
        playerY = 7,
        facing = FacingDirection.UP,
        isBossDefeated = true,
      )
    assertEquals(InteractionKind.RIVAL, bossPromptAfter?.kind)
    assertEquals("Boss Defeated", bossPromptAfter?.label)

    // Next portal is at (9, 7); player standing at (8, 7) facing RIGHT
    val portalLocked =
      WorldInteractionManager.findNearbyInteraction(
        zone = verdant,
        playerX = 8,
        playerY = 7,
        facing = FacingDirection.RIGHT,
        isNextPortalLocked = true,
      )
    assertEquals(InteractionKind.PORTAL_NEXT, portalLocked?.kind)
    assertEquals("Region Locked", portalLocked?.label)

    val portalUnlocked =
      WorldInteractionManager.findNearbyInteraction(
        zone = verdant,
        playerX = 8,
        playerY = 7,
        facing = FacingDirection.RIGHT,
        isNextPortalLocked = false,
      )
    assertEquals(InteractionKind.PORTAL_NEXT, portalUnlocked?.kind)
    assertEquals("Next Region", portalUnlocked?.label)
  }

  @Test
  fun `viewModel gates locked regions, awards boss badge once, and unlocks next region`() {
    val app = ApplicationProvider.getApplicationContext<PokeRealmApp>()
    runBlocking { app.repository.startNewGame("Ashwin", starterSpeciesId = 4) }
    val vm = GameViewModel(app)

    waitUntil { vm.trainerProfile.value != null && vm.party.value.isNotEmpty() }

    val sapphire = SeedCatalog.zoneById("sapphire_coast")
    val verdant = SeedCatalog.zoneById("verdant_meadow")

    // 1. Direct ViewModel call to switch to locked region must be rejected
    vm.switchZone("sapphire_coast")
    pumpLooper(250)
    assertEquals("verdant_meadow", vm.trainerProfile.value?.currentZoneId)
    assertTrue(vm.bannerMessage.value?.contains("locked", ignoreCase = true) == true)

    // 2. Moving onto PORTAL_NEXT at (9, 7) must not cross into Sapphire Coast
    runBlocking { app.repository.saveTrainerPosition("verdant_meadow", x = 8, y = 7, addSteps = 0) }
    waitUntil { vm.trainerProfile.value?.playerX == 8 && vm.trainerProfile.value?.playerY == 7 }
    vm.movePlayer(1, 0)
    pumpLooper(250)
    assertEquals("verdant_meadow", vm.trainerProfile.value?.currentZoneId)
    assertTrue(vm.bannerMessage.value?.contains("locked", ignoreCase = true) == true)

    // 3. Direct ViewModel call to challenge locked region's boss must be rejected
    vm.startBossBattle(sapphire)
    pumpLooper(250)
    assertNull(vm.battleState.value)

    // 4. Power up starter so Verdant Meadow boss roster resolves deterministically
    runBlocking {
      val starter = vm.party.value.first()
      app.repository.updateOwnedPokemon(
        starter.copy(
          level = 40,
          attack = 220,
          specialAttack = 220,
          currentHp = 220,
          maxHp = 220,
        )
      )
    }
    waitUntil { vm.party.value.firstOrNull()?.level == 40 }

    val coinsBefore = vm.trainerProfile.value!!.coins
    vm.startBossBattle(verdant)
    waitUntil(timeoutMs = 5_000L) { vm.battleState.value != null }
    assertEquals("verdant_meadow", vm.battleState.value?.classicBossZoneId)
    assertTrue((vm.battleState.value?.enemyRoster?.size ?: 0) >= 2)

    // Execute attacks until all Pokémon in Leo's roster faint
    var turnSafety = 0
    while (vm.battleState.value?.outcome == BattleOutcome.ONGOING && turnSafety < 10) {
      turnSafety++
      val prevLog = vm.battleState.value?.battleLog
      val prevEnemyIdx = vm.battleState.value?.activeEnemyIndex
      vm.useMove(0)
      waitUntil(timeoutMs = 5_000L) {
        val state = vm.battleState.value
        state?.outcome != BattleOutcome.ONGOING ||
          state.activeEnemyIndex != prevEnemyIdx ||
          state.battleLog != prevLog
      }
    }
    waitUntil(timeoutMs = 5_000L) { vm.battleState.value?.outcome == BattleOutcome.VICTORY }
    vm.closeBattle()
    vm.dismissModal()
    pumpLooper(250)

    val afterVictory = vm.trainerProfile.value!!
    assertEquals(1, afterVictory.badges)
    assertEquals(setOf("verdant_meadow"), afterVictory.completedRegionIds)
    assertEquals(setOf("verdant_meadow"), afterVictory.defeatedBossIds)
    assertEquals(setOf("badge_verdant_meadow"), afterVictory.earnedBadgeIds)
    assertEquals(setOf("verdant_meadow", "sapphire_coast"), afterVictory.unlockedRegionIds)
    assertTrue(afterVictory.coins > coinsBefore)

    // Region states updated
    val states = vm.regionProgressStates.value
    assertTrue(states.first { it.zone.id == "verdant_meadow" }.isCompleted)
    assertTrue(states.first { it.zone.id == "sapphire_coast" }.isUnlocked)
    assertFalse(states.first { it.zone.id == "mystic_ruins" }.isUnlocked)

    // 5. Re-challenging defeated boss via direct call OR NPC interaction is blocked
    vm.startBossBattle(verdant)
    pumpLooper(250)
    assertNull(vm.battleState.value)
    assertTrue(vm.bannerMessage.value?.contains("already defeated", ignoreCase = true) == true)

    runBlocking { app.repository.saveTrainerPosition("verdant_meadow", x = 3, y = 7, addSteps = 0) }
    waitUntil { vm.trainerProfile.value?.playerX == 3 && vm.trainerProfile.value?.playerY == 7 }
    vm.faceAndInteract(3, 6)
    pumpLooper(250)
    assertNull(vm.battleState.value)
    assertEquals(1, vm.trainerProfile.value?.badges)

    // 6. Unlocked Sapphire Coast is now accessible, and Verdant Meadow remains accessible
    vm.switchZone("sapphire_coast")
    waitUntil { vm.trainerProfile.value?.currentZoneId == "sapphire_coast" }
    assertEquals("sapphire_coast", vm.trainerProfile.value?.currentZoneId)

    vm.switchZone("verdant_meadow")
    waitUntil { vm.trainerProfile.value?.currentZoneId == "verdant_meadow" }
    assertEquals("verdant_meadow", vm.trainerProfile.value?.currentZoneId)

    runBlocking { app.repository.clearUserProgress() }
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

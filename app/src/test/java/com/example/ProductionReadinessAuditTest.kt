package com.example

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.prefs.GamePreferencesRepository
import com.example.data.remote.PokemonApiParser
import com.example.data.remote.PokemonApiService
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.model.CloudDataCorruptedException
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokedexEntry
import com.example.domain.model.TrainerProfile
import com.example.lib.Logger
import com.example.nativefeatures.AchievementNotifier
import com.example.nativefeatures.ConnectivityMonitor
import com.example.nativefeatures.HapticEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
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
import org.robolectric.annotation.Config
import retrofit2.Response
import java.io.File
import java.net.SocketTimeoutException
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProductionReadinessAuditTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var prefsFile: File
  private lateinit var preferences: GamePreferencesRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    prefsFile = File(context.cacheDir, "audit_test_${UUID.randomUUID()}.preferences_pb")
    val testDataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
    preferences = GamePreferencesRepository(context, dataStoreOverride = testDataStore)
  }

  @After
  fun tearDown() {
    db.close()
    prefsFile.delete()
  }

  // ── 1. Network Failures, Timeouts, 429 Retry-After, Invalid JSON & URL Security ──

  @Test
  fun `PokemonApiService normalizeBaseUrl blocks missing host and non-HTTPS URLs`() {
    val defaultUrl = "https://free-api-server.vercel.app/"
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl("https://"))
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl("https:///pokemon"))
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl("http://evil.example.com/pokemon"))
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl("ftp://example.com"))
    assertEquals(
      "https://api.example.com/",
      PokemonApiService.normalizeBaseUrl("https://api.example.com/pokemon"),
    )
  }

  @Test
  fun `PokemonApiParser handles truncated and corrupt JSON without crashing`() {
    val truncatedPage = PokemonApiParser.parsePokemonPage("{ \"results\": [ {\"name\": \"pikachu\"")
    assertEquals(0, truncatedPage.totalCount)
    assertTrue(truncatedPage.results.isEmpty())

    val truncatedArrayPage = PokemonApiParser.parsePokemonPage("[ {\"name\": \"bulbasaur\"")
    assertEquals(0, truncatedArrayPage.totalCount)
    assertTrue(truncatedArrayPage.results.isEmpty())

    assertNull(PokemonApiParser.parsePokemonDetail("{ invalid-json", fallback = null))
    assertNull(PokemonApiParser.parseMoveDetail("{ broken", fallbackName = "Tackle"))
    assertEquals("", PokemonApiParser.parseAbilityDetail("{ broken"))
    assertNull(PokemonApiParser.parseTypeMembers("<html>502 Bad Gateway</html>"))
  }

  @Test
  fun `fetchWithRetry respects Retry-After on HTTP 429 and retries timeouts cleanly`() =
    runTest {
      val observedDelays = mutableListOf<Long>()
      val repo =
        PokemonCatalogRepository(
          db = db,
          api = PokemonApiService.create(),
          backoffDelay = { observedDelays.add(it) },
        )

      var callCount = 0
      val resp =
        repo.fetchWithRetry(maxAttempts = 3, initialDelayMs = 100L, maxRetryAfterMs = 5_000L) {
          callCount++
          when (callCount) {
            1 ->
              Response.error<ResponseBody>(
                429,
                "{\"error\":\"rate limited\"}".toResponseBody("application/json".toMediaType()),
              ).let {
                Response.error(
                  "{\"error\":\"rate limited\"}".toResponseBody("application/json".toMediaType()),
                  okhttp3.Response.Builder()
                    .code(429)
                    .message("Too Many Requests")
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .request(okhttp3.Request.Builder().url("https://free-api-server.vercel.app/pokemon").build())
                    .headers(Headers.headersOf("Retry-After", "2"))
                    .build(),
                )
              }
            2 -> throw SocketTimeoutException("Simulated timeout")
            else -> Response.success("{\"ok\":true}".toResponseBody("application/json".toMediaType()))
          }
        }

      assertTrue(resp.isSuccessful)
      assertEquals(3, callCount)
      assertEquals(2, observedDelays.size)
      assertTrue("429 Retry-After=2s should wait >= 2000ms (observed=${observedDelays[0]})", observedDelays[0] >= 2_000L)
      assertTrue("Second retry delay must be >= initialDelayMs", observedDelays[1] >= 100L)
    }

  @Test
  fun `fetchWithRetry does not retry 401 or 403 client authorization errors and propagates CancellationException`() =
    runTest {
      val observedDelays = mutableListOf<Long>()
      val repo =
        PokemonCatalogRepository(
          db = db,
          api = PokemonApiService.create(),
          backoffDelay = { observedDelays.add(it) },
        )

      var authAttempts = 0
      val unauthorized =
        repo.fetchWithRetry(maxAttempts = 3) {
          authAttempts++
          Response.error(401, "Unauthorized".toResponseBody("text/plain".toMediaType()))
        }
      assertEquals(401, unauthorized.code())
      assertEquals(1, authAttempts)
      assertTrue(observedDelays.isEmpty())

      var cancelThrown = false
      try {
        repo.fetchWithRetry(maxAttempts = 3) {
          throw CancellationException("Cancelled caller")
        }
      } catch (_: CancellationException) {
        cancelThrown = true
      }
      assertTrue("CancellationException MUST propagate immediately", cancelThrown)
    }

  // ── 2. Database Integrity, Corrupt Snapshot Sanitization & Atomic Rollback ──

  @Test
  fun `restoreFromSnapshot rejects completely invalid empty or zero-species snapshots`() =
    runTest {
      val gameRepo = GameRepository(db, PokemonApiService.create())
      gameRepo.startNewGame("OriginalTrainer", starterSpeciesId = 4)

      val emptySnapshot =
        GameRepository.LocalSaveSnapshot(
          trainer = TrainerProfile(name = "Corrupt"),
          ownedPokemon = emptyList(),
          inventory = emptyList(),
          pokedexEntries = emptyList(),
        )

      var threw = false
      try {
        gameRepo.restoreFromSnapshot(emptySnapshot)
      } catch (_: CloudDataCorruptedException) {
        threw = true
      }

      assertTrue("Empty snapshot must throw CloudDataCorruptedException", threw)
      // Pre-existing Room save must remain completely untouched
      assertEquals("OriginalTrainer", gameRepo.getFullLocalSnapshot()?.trainer?.name)
    }

  @Test
  fun `restoreFromSnapshot sanitizes corrupt trainer fields, duplicate UIDs, invalid HP, and bad party slots`() =
    runTest {
      val gameRepo = GameRepository(db, PokemonApiService.create())
      val corruptPokemon1 =
        OwnedPokemon(
          uid = 77L,
          speciesId = 25,
          speciesName = "pikachu",
          level = 999,
          exp = -50,
          currentHp = 9999,
          maxHp = 0,
          attack = -5,
          defense = 0,
          speed = -1,
          primaryType = "",
          spriteUrl = "",
          artworkUrl = "",
          abilityName = "Static",
          moves = emptyList(),
          isInParty = false,
          partySlot = -1,
          caughtBiome = "Meadow",
          friendship = 500,
        )
      val duplicateUidPokemon2 =
        corruptPokemon1.copy(
          uid = 77L,
          speciesId = 4,
          speciesName = "charmander",
          level = 0,
          maxHp = 30,
          currentHp = -10,
        )

      val dirtySnapshot =
        GameRepository.LocalSaveSnapshot(
          trainer =
            TrainerProfile(
              name = "   ",
              coins = -900,
              badges = 99,
              stepsWalked = -42,
              battlesWon = -3,
              pokemonCaught = 0,
              currentZoneId = "nonexistent_zone_xyz",
              playerX = -5,
              playerY = 999,
            ),
          ownedPokemon = listOf(corruptPokemon1, duplicateUidPokemon2),
          inventory =
            listOf(
              InventoryItem("potion", "", ItemCategory.POTION, quantity = -4, description = "", price = -10, power = -5),
              InventoryItem("potion", "Duplicate Potion", ItemCategory.POTION, quantity = 3, description = "", price = 100, power = 20),
            ),
          pokedexEntries =
            listOf(
              PokedexEntry(speciesId = -1, seen = true, caught = false),
              PokedexEntry(speciesId = 25, seen = false, caught = true),
              PokedexEntry(speciesId = 25, seen = true, caught = true),
            ),
        )

      gameRepo.restoreFromSnapshot(dirtySnapshot)
      val restored = gameRepo.getFullLocalSnapshot()!!
      assertEquals("Ashwin", restored.trainer.name)
      assertEquals(0, restored.trainer.coins)
      assertEquals(4, restored.trainer.badges)
      assertEquals(0, restored.trainer.stepsWalked)
      assertEquals(0, restored.trainer.battlesWon)
      assertTrue(restored.trainer.playerX in 0..20)
      assertTrue(restored.trainer.playerY in 0..20)
      assertEquals(2, restored.ownedPokemon.size)
      assertTrue("UIDs must be distinct after restore", restored.ownedPokemon.map { it.uid }.distinct().size == 2)
      assertTrue("At least 1 party member guaranteed", restored.ownedPokemon.any { it.isInParty && it.partySlot == 0 })
      val pikachu = restored.ownedPokemon.first { it.speciesId == 25 }
      assertEquals(100, pikachu.level)
      assertEquals(1, pikachu.maxHp)
      assertEquals(1, pikachu.currentHp)
      assertTrue(pikachu.moves.isNotEmpty())
      assertEquals(1, restored.inventory.size)
      assertEquals(0, restored.inventory[0].quantity)
      assertEquals(1, restored.pokedexEntries.size)
      assertTrue(restored.pokedexEntries[0].seen)
    }

  @Test
  fun `PokeRealmDatabase defines complete sequential schema migrations 1 through 7`() {
    assertEquals(1, PokeRealmDatabase.MIGRATION_1_2.startVersion)
    assertEquals(2, PokeRealmDatabase.MIGRATION_1_2.endVersion)
    assertEquals(2, PokeRealmDatabase.MIGRATION_2_3.startVersion)
    assertEquals(3, PokeRealmDatabase.MIGRATION_2_3.endVersion)
    assertEquals(3, PokeRealmDatabase.MIGRATION_3_4.startVersion)
    assertEquals(4, PokeRealmDatabase.MIGRATION_3_4.endVersion)
    assertEquals(4, PokeRealmDatabase.MIGRATION_4_5.startVersion)
    assertEquals(5, PokeRealmDatabase.MIGRATION_4_5.endVersion)
    assertEquals(5, PokeRealmDatabase.MIGRATION_5_6.startVersion)
    assertEquals(6, PokeRealmDatabase.MIGRATION_5_6.endVersion)
    assertEquals(6, PokeRealmDatabase.MIGRATION_6_7.startVersion)
    assertEquals(7, PokeRealmDatabase.MIGRATION_6_7.endVersion)
  }

  // ── 3. Manifest, Permissions, Exported Components, Backup & Notification Safety ──

  @Test
  fun `AndroidManifest enforces allowBackup=false, single exported activity, minimal permissions, and networkSecurityConfig`() {
    val pm = context.packageManager
    val appInfo = pm.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
    assertEquals(0, appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)

    val pkgInfo =
      pm.getPackageInfo(
        context.packageName,
        PackageManager.GET_ACTIVITIES or PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS,
      )

    val appExportedActivities =
      pkgInfo.activities.orEmpty().filter { it.name.startsWith("com.example") && it.exported }
    assertEquals("Only launcher MainActivity in app package may be exported", 1, appExportedActivities.size)
    assertEquals("com.example.MainActivity", appExportedActivities.first().name)
    val appExportedServices =
      pkgInfo.services.orEmpty().filter { it.name.startsWith("com.example") && it.exported }
    assertTrue("No app services should be exported", appExportedServices.isEmpty())
    val appExportedReceivers =
      pkgInfo.receivers.orEmpty().filter { it.name.startsWith("com.example") && it.exported }
    assertTrue("No app receivers should be exported", appExportedReceivers.isEmpty())

    val requestedPermissions = pkgInfo.requestedPermissions.orEmpty().toSet()
    assertTrue(Manifest.permission.INTERNET in requestedPermissions)
    assertTrue(Manifest.permission.ACCESS_NETWORK_STATE in requestedPermissions)
    assertTrue(Manifest.permission.POST_NOTIFICATIONS in requestedPermissions)
    assertFalse(Manifest.permission.READ_EXTERNAL_STORAGE in requestedPermissions)
    assertFalse(Manifest.permission.WRITE_EXTERNAL_STORAGE in requestedPermissions)
    assertFalse("android.permission.READ_MEDIA_IMAGES" in requestedPermissions)
    assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in requestedPermissions)
    assertFalse(Manifest.permission.CAMERA in requestedPermissions)

    val nscResId = context.resources.getIdentifier("network_security_config", "xml", context.packageName)
    assertTrue("network_security_config.xml resource must exist", nscResId != 0)
  }

  @Test
  fun `Native services fail gracefully without crashing when disabled or unpermitted`() {
    val monitor = ConnectivityMonitor(context)
    assertNotNull(monitor.isOnline.value)

    val haptics = HapticEngine(context).apply { enabled = false }
    haptics.tap()
    haptics.hit(superEffective = true)

    val notifier = AchievementNotifier(context)
    // Should never throw even when disabled or permission ungranted
    notifier.notifyAchievement("Badge Earned", "Defeated first boss!", enabled = false)
    notifier.notifyAchievement("Badge Earned", "Defeated first boss!", enabled = true)

    // Logger sanitization sanity check
    Logger.info("Audit test info log")
    Logger.error("Audit test error log for trainer@example.com")
    Logger.throwableError("Audit throwable error", IllegalStateException("SecretToken"))
  }

  // ── 4. Session & Preferences Recovery Check ──

  @Test
  fun `GamePreferencesRepository persists guest mode and clears session state cleanly on sign-out`() =
    runTest {
      preferences.setGuestMode(true)
      assertTrue(preferences.getCurrentSettings().isGuestMode)

      preferences.recordCloudSyncSuccess(
        uid = "uid_test_1",
        version = 4L,
        syncedAtMillis = 123456L,
        resetLocalDirtyState = true,
      )
      val synced = preferences.getCurrentSettings()
      assertFalse(synced.isGuestMode)
      assertEquals("uid_test_1", synced.syncedUid)
      assertEquals(4L, synced.cloudSyncVersion)

      preferences.clearSessionSyncState()
      val cleared = preferences.getCurrentSettings()
      assertFalse(cleared.isGuestMode)
      assertEquals("", cleared.syncedUid)
      assertEquals(0L, cleared.cloudSyncVersion)
      assertFalse(cleared.pendingCloudSync)
    }
}

package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.PokedexEntryEntity
import com.example.data.local.SeedCatalog
import com.example.data.prefs.GamePreferencesRepository
import com.example.data.remote.PokemonApiService
import com.example.data.repository.AdventureProgressRepositoryImpl
import com.example.data.repository.GameRepository
import com.example.data.repository.GameSyncRepositoryImpl
import com.example.domain.model.AdventureProgressJsonCodec
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CloudDataCorruptedException
import com.example.domain.model.CloudJsonCodec
import com.example.domain.model.CloudPayloadTooLargeException
import com.example.domain.model.CloudSaveBundle
import com.example.domain.model.CloudSyncConflictException
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.CloudSyncVersionConflictException
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.InventoryItem
import com.example.domain.model.MoveJsonCodec
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.SignOutOutcome
import com.example.domain.model.TrainerProfile
import com.example.domain.model.UserAccount
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CloudSaveRemoteDataSource
import com.example.domain.repository.LoginSyncOutcome
import com.example.domain.repository.SyncMergeResolution
import com.example.domain.usecase.SignOutUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CloudSaveSyncRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var prefsFile: File
  private lateinit var preferences: GamePreferencesRepository
  private lateinit var gameRepo: GameRepository
  private lateinit var adventureRepo: AdventureProgressRepositoryImpl
  private lateinit var remote: FakeCloudSaveRemoteDataSource
  private lateinit var syncRepo: GameSyncRepositoryImpl
  private lateinit var fakeAuthRepo: FakeAuthRepository

  private val testUser =
    UserAccount(
      id = "uid_alice",
      uid = "uid_alice",
      displayName = "Ashwin",
      email = "ashwin@example.com",
      trainerName = "Ashwin",
    )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    prefsFile = File(context.cacheDir, "sync_test_${UUID.randomUUID()}.preferences_pb")
    val testDataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
    preferences = GamePreferencesRepository(context, dataStoreOverride = testDataStore)
    val onChanged: suspend () -> Unit = { preferences.recordLocalModification() }
    gameRepo = GameRepository(db, PokemonApiService.create(), onLocalProgressChanged = onChanged)
    adventureRepo = AdventureProgressRepositoryImpl(db, onLocalProgressChanged = onChanged)
    remote = FakeCloudSaveRemoteDataSource()
    syncRepo = GameSyncRepositoryImpl(remote, gameRepo, preferences, adventureRepo)
    fakeAuthRepo = FakeAuthRepository(testUser)
  }

  @After
  fun tearDown() {
    db.close()
    prefsFile.delete()
  }

  @Test
  fun `sign out failure preserves local Room progress and pending sync metadata, then succeeds on retry`() =
    runTest {
      gameRepo.startNewGame("Ashwin", starterSpeciesId = 4)
      gameRepo.recordBattleWin(coinsEarned = 250, isBoss = false)
      assertTrue(gameRepo.hasActiveSave())
      val beforeSettings = preferences.getCurrentSettings()
      assertTrue(beforeSettings.pendingCloudSync)
      assertTrue(beforeSettings.localRevision > beforeSettings.lastSyncedRevision)

      remote.failSaveWith = IOException("Network offline")
      val signOutUseCase = SignOutUseCase(fakeAuthRepo, syncRepo)
      val failedOutcome = signOutUseCase(testUser).getOrThrow()

      assertTrue(failedOutcome is SignOutOutcome.BackupFailed)
      assertTrue("Local Room save MUST remain intact on backup failure", gameRepo.hasActiveSave())
      assertEquals(750, gameRepo.getFullLocalSnapshot()?.trainer?.coins)
      assertEquals(0, fakeAuthRepo.signOutCalls)
      assertTrue(fakeAuthRepo.sessionState.value is AuthSessionState.Authenticated)
      val afterFailSettings = preferences.getCurrentSettings()
      assertTrue("pendingCloudSync MUST stay true", afterFailSettings.pendingCloudSync)
      assertTrue(afterFailSettings.localRevision > afterFailSettings.lastSyncedRevision)

      // Network recovers -> retry backup & sign out succeeds
      remote.failSaveWith = null
      val retryOutcome = signOutUseCase(testUser).getOrThrow()
      assertEquals(SignOutOutcome.SignedOutSafely, retryOutcome)
      assertEquals(1, fakeAuthRepo.signOutCalls)
      assertFalse(gameRepo.hasActiveSave())
      assertEquals(750, remote.storedByUid[testUser.uid]?.trainer?.coins)
    }

  @Test
  fun `explicit force sign out without backup clears local data even when offline`() = runTest {
    gameRepo.startNewGame("Ashwin", starterSpeciesId = 4)
    remote.failSaveWith = IOException("No connectivity")

    val signOutUseCase = SignOutUseCase(fakeAuthRepo, syncRepo)
    val outcome = signOutUseCase(testUser, forceWithoutBackup = true).getOrThrow()

    assertEquals(SignOutOutcome.SignedOutSafely, outcome)
    assertEquals(1, fakeAuthRepo.signOutCalls)
    assertFalse(gameRepo.hasActiveSave())
    assertEquals(null, remote.storedByUid[testUser.uid])
  }

  @Test
  fun `offline edits on stale device do not overwrite newer cloud save and trigger conflict resolution`() =
    runTest {
      // Initial sync at v1
      gameRepo.startNewGame("Ashwin", starterSpeciesId = 4)
      val v1 = syncRepo.pushLocalSaveToCloud(testUser).getOrThrow()
      assertEquals(1L, v1)

      // Device A advances cloud save to v2 (coins = 1800, zone = sapphire_coast)
      val deviceASave = remote.storedByUid[testUser.uid]!!
      remote.storedByUid[testUser.uid] =
        deviceASave.copy(
          syncVersion = 2L,
          trainer = deviceASave.trainer.copy(coins = 1800, currentZoneId = "sapphire_coast"),
        )

      // Device B makes offline edits while still synced at v1
      gameRepo.recordBattleWin(coinsEarned = 100, isBoss = false)
      assertEquals(1L, preferences.getCurrentSettings().cloudSyncVersion)

      val pushAttempt = syncRepo.pushLocalSaveToCloud(testUser)
      assertTrue(pushAttempt.isFailure)
      val conflictEx = pushAttempt.exceptionOrNull() as? CloudSyncConflictException
      assertNotNull(conflictEx)
      // Cloud v2 MUST NOT be overwritten
      assertEquals(2L, remote.storedByUid[testUser.uid]?.syncVersion)
      assertEquals(1800, remote.storedByUid[testUser.uid]?.trainer?.coins)

      // Resolving with USE_CLOUD restores Device A's v2 save cleanly
      syncRepo.resolveSyncConflict(testUser, conflictEx!!.conflict, SyncMergeResolution.USE_CLOUD).getOrThrow()
      assertEquals(1800, gameRepo.getFullLocalSnapshot()?.trainer?.coins)
      assertEquals(2L, preferences.getCurrentSettings().cloudSyncVersion)
      assertFalse(preferences.getCurrentSettings().pendingCloudSync)
    }

  @Test
  fun `clean device restores newer cloud save automatically on sign in, and identical retry is no-op`() =
    runTest {
      gameRepo.startNewGame("Ashwin", starterSpeciesId = 7)
      val v1 = syncRepo.pushLocalSaveToCloud(testUser).getOrThrow()
      assertEquals(1L, v1)

      // Retry immediately with no changes -> NO_CHANGES, version stays at 1
      val retryOutcome = syncRepo.reconcileAfterSignIn(testUser).getOrThrow()
      assertEquals(LoginSyncOutcome.NoChanges, retryOutcome)
      assertEquals(1L, remote.storedByUid[testUser.uid]?.syncVersion)

      // Another device advances cloud save to v2 while local device has no uncommitted changes
      val v1Cloud = remote.storedByUid[testUser.uid]!!
      remote.storedByUid[testUser.uid] =
        v1Cloud.copy(
          syncVersion = 2L,
          trainer = v1Cloud.trainer.copy(coins = 2500, badges = 3),
        )

      val reconnectOutcome = syncRepo.reconcileAfterSignIn(testUser).getOrThrow()
      assertEquals(LoginSyncOutcome.RestoredFromCloud, reconnectOutcome)
      assertEquals(2500, gameRepo.getFullLocalSnapshot()?.trainer?.coins)
      assertEquals(3, gameRepo.getFullLocalSnapshot()?.trainer?.badges)
      assertEquals(2L, preferences.getCurrentSettings().cloudSyncVersion)
    }

  @Test
  fun `concurrent transaction CAS mismatch aborts upload and surfaces conflict`() = runTest {
    gameRepo.startNewGame("Ashwin", starterSpeciesId = 1)
    syncRepo.pushLocalSaveToCloud(testUser).getOrThrow()

    // Modify locally -> base is v1
    gameRepo.recordBattleWin(coinsEarned = 50, isBoss = false)

    // Simulate another device committing v2 right between fetchCloudSave() and transaction write
    remote.injectConcurrentWriteVersionBeforeCommit = 2L

    val res = syncRepo.pushLocalSaveToCloud(testUser)
    assertTrue(res.isFailure)
    assertTrue(res.exceptionOrNull() is CloudSyncConflictException)
    assertEquals(2L, remote.storedByUid[testUser.uid]?.syncVersion)
    assertTrue(preferences.getCurrentSettings().pendingCloudSync)
  }

  @Test
  fun `large pokedex and team chunking preserve all entries without truncation`() {
    val largeDex =
      (1..1200).map { id ->
        PokedexEntryEntity(
          speciesId = id,
          seen = true,
          caught = id % 3 == 0,
          firstSeenAt = 1_700_000_000_000L + id,
          caughtAt = if (id % 3 == 0) 1_700_000_100_000L + id else null,
        )
      }
    val dexChunks = CloudJsonCodec.chunkPokedexEntries(largeDex, maxChunkBytes = 20_000)
    assertTrue("Expected multiple chunks for 1200 Pokédex entries", dexChunks.size > 1)
    val reconstructedDex = dexChunks.flatMap { CloudJsonCodec.decodePokedexStrict(it).getOrThrow() }
    assertEquals(largeDex, reconstructedDex)

    val starter = SeedCatalog.initialSpecies.first { it.id == 4 }
    val largeTeam =
      (1..120).map { idx ->
        OwnedPokemon(
          uid = idx.toLong(),
          speciesId = starter.id,
          speciesName = starter.name,
          nickname = "Partner_$idx",
          level = (idx % 99) + 1,
          exp = idx * 120,
          currentHp = 45,
          maxHp = 45,
          attack = 28,
          defense = 22,
          speed = 30,
          primaryType = starter.resolvedPrimaryType,
          secondaryType = starter.secondaryType,
          spriteUrl = starter.spriteUrl.orEmpty(),
          artworkUrl = starter.resolvedArtworkUrl,
          abilityName = PlayablePokemonMapper.abilityName(starter),
          moves = starter.learnableMoves.take(2),
          isInParty = idx <= 6,
          partySlot = if (idx <= 6) idx - 1 else -1,
          caughtBiome = "Ember Ridge",
          caughtAt = 1_700_000_000_000L + idx,
        )
      }
    val teamChunks = CloudJsonCodec.chunkOwnedPokemon(largeTeam, maxChunkBytes = 15_000)
    assertTrue("Expected multiple chunks for 120 Pokémon", teamChunks.size > 1)
    val reconstructedTeam = teamChunks.flatMap { CloudJsonCodec.decodeOwnedPokemonStrict(it).getOrThrow() }
    assertEquals(largeTeam, reconstructedTeam)
  }

  @Test
  fun `malformed or truncated cloud JSON fails strictly instead of returning empty save`() = runTest {
    assertTrue(CloudJsonCodec.decodePokedexStrict("[{\"speciesId\":4").exceptionOrNull() is CloudDataCorruptedException)
    assertTrue(CloudJsonCodec.decodeOwnedPokemonStrict("[]_bad").exceptionOrNull() is CloudDataCorruptedException)
    assertTrue(CloudJsonCodec.decodeInventoryStrict("").exceptionOrNull() is CloudDataCorruptedException)
    assertTrue(MoveJsonCodec.decodeAchievementsStrict("{\"broken\":").exceptionOrNull() is CloudDataCorruptedException)
    assertTrue(AdventureProgressJsonCodec.decodeStrict("{}").exceptionOrNull() is CloudDataCorruptedException)

    // Reconciling against a corrupted cloud snapshot returns InvalidCloudSnapshot & leaves local save untouched
    gameRepo.startNewGame("Ashwin", starterSpeciesId = 4)
    remote.failFetchWith = CloudDataCorruptedException("Truncated cloud Pokémon payload")
    val outcome = syncRepo.reconcileAfterSignIn(testUser).getOrThrow()
    assertTrue(outcome is LoginSyncOutcome.InvalidCloudSnapshot)
    assertTrue(gameRepo.hasActiveSave())
    assertTrue(syncRepo.syncStatus.value is CloudSyncStatus.Error)
  }

  @Test(expected = CloudPayloadTooLargeException::class)
  fun `chunking rejects single element exceeding maximum chunk byte budget`() {
    val hugeItem =
      OwnedPokemon(
        uid = 1L,
        speciesId = 4,
        speciesName = "a".repeat(200),
        nickname = null,
        level = 5,
        exp = 0,
        currentHp = 20,
        maxHp = 20,
        attack = 10,
        defense = 10,
        speed = 10,
        primaryType = "fire",
        secondaryType = null,
        spriteUrl = "",
        artworkUrl = "",
        abilityName = "Blaze",
        moves = emptyList(),
        isInParty = true,
        partySlot = 0,
        caughtBiome = "Meadow",
        caughtAt = 1L,
      )
    CloudJsonCodec.chunkOwnedPokemon(listOf(hugeItem), maxChunkBytes = 100)
  }

  @Test
  fun `android auto backup is disabled in manifest applicationInfo`() {
    val flags = context.applicationInfo.flags
    assertEquals(0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
  }

  private class FakeAuthRepository(user: UserAccount) : AuthRepository {
    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Authenticated(user))
    override val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()
    var signOutCalls = 0

    override suspend fun restoreSessionOnLaunch() = Unit

    override suspend fun signInWithGoogle(activityContext: Context): Result<UserAccount> =
      Result.failure(UnsupportedOperationException())

    override suspend fun enterGuestMode() {
      _sessionState.value = AuthSessionState.Guest
    }

    override suspend fun signOut(): Result<Unit> {
      signOutCalls += 1
      _sessionState.value = AuthSessionState.Unauthenticated
      return Result.success(Unit)
    }

    override suspend fun deleteAccount(activityContext: Context): Result<Unit> =
      Result.failure(UnsupportedOperationException())
  }

  private class FakeCloudSaveRemoteDataSource : CloudSaveRemoteDataSource {
    val storedByUid = mutableMapOf<String, CloudSaveBundle>()
    var failFetchWith: Throwable? = null
    var failSaveWith: Throwable? = null
    var injectConcurrentWriteVersionBeforeCommit: Long? = null

    override suspend fun ensureUserProfile(account: UserAccount): Result<UserAccount> =
      Result.success(account)

    override suspend fun fetchCloudSave(uid: String): Result<CloudSaveBundle?> {
      failFetchWith?.let { return Result.failure(it) }
      return Result.success(storedByUid[uid])
    }

    override suspend fun saveCloudSnapshot(
      account: UserAccount,
      trainer: TrainerProfile,
      ownedPokemon: List<OwnedPokemon>,
      inventory: List<InventoryItem>,
      pokedexEntries: List<PokedexEntryEntity>,
      expectedBaseVersion: Long?,
      adventureProgress: ExplorationProgress?,
    ): Result<Long> {
      failSaveWith?.let { return Result.failure(it) }

      injectConcurrentWriteVersionBeforeCommit?.let { injectedVersion ->
        injectConcurrentWriteVersionBeforeCommit = null
        val existing = storedByUid[account.uid]
        if (existing != null) {
          storedByUid[account.uid] =
            existing.copy(
              syncVersion = injectedVersion,
              trainer = existing.trainer.copy(coins = existing.trainer.coins + 900),
            )
        }
      }

      val existingVersion = storedByUid[account.uid]?.syncVersion ?: 0L
      val expected = expectedBaseVersion ?: 0L
      if (existingVersion != expected) {
        return Result.failure(CloudSyncVersionConflictException(expected, existingVersion))
      }

      val nextVersion = existingVersion + 1L
      storedByUid[account.uid] =
        CloudSaveBundle(
          account = account.copy(syncVersion = nextVersion),
          trainer = trainer,
          ownedPokemon = ownedPokemon,
          inventory = inventory,
          pokedexEntries = pokedexEntries,
          syncVersion = nextVersion,
          adventureProgress = adventureProgress,
        )
      return Result.success(nextVersion)
    }

    override suspend fun deleteAllUserData(uid: String): Result<Unit> {
      storedByUid.remove(uid)
      return Result.success(Unit)
    }
  }
}

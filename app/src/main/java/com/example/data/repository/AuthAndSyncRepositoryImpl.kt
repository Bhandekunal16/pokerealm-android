package com.example.data.repository

import android.content.Context
import com.example.data.firebase.FirebaseAuthDataSource
import com.example.data.prefs.GamePreferencesRepository
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CloudDataCorruptedException
import com.example.domain.model.CloudPayloadTooLargeException
import com.example.domain.model.CloudSaveBundle
import com.example.domain.model.CloudSyncConflictException
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.CloudSyncVersionConflictException
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.SaveSyncComparison
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.SyncConflictInfo
import com.example.domain.model.UserAccount
import com.example.domain.repository.AdventureProgressRepository
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CloudSaveRemoteDataSource
import com.example.domain.repository.GameSyncRepository
import com.example.domain.repository.LoginSyncOutcome
import com.example.domain.repository.SyncMergeResolution
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthRepositoryImpl(
  private val authDataSource: FirebaseAuthDataSource,
  private val firestoreDataSource: CloudSaveRemoteDataSource,
  private val preferences: GamePreferencesRepository,
) : AuthRepository {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Restoring)
  override val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

  init {
    scope.launch { restoreSessionOnLaunch() }
    scope.launch {
      authDataSource.authStateFlow().collect { firebaseUser ->
        val currentState = _sessionState.value
        if (firebaseUser == null && currentState is AuthSessionState.Authenticated) {
          preferences.clearSessionSyncState()
          _sessionState.value = AuthSessionState.Unauthenticated
        }
      }
    }
  }

  override suspend fun restoreSessionOnLaunch() {
    try {
      val settings = preferences.getCurrentSettings()
      val firebaseUser = authDataSource.currentUser()
      if (firebaseUser != null) {
        val mapped = mapFirebaseUser(firebaseUser, settings.cloudSyncVersion.coerceAtLeast(1L))
        val ensured = firestoreDataSource.ensureUserProfile(mapped).getOrDefault(mapped)
        _sessionState.value = AuthSessionState.Authenticated(ensured)
        return
      }
      _sessionState.value =
        if (settings.isGuestMode) AuthSessionState.Guest else AuthSessionState.Unauthenticated
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      _sessionState.value = AuthSessionState.Unauthenticated
    }
  }

  override suspend fun signInWithGoogle(activityContext: Context): Result<UserAccount> {
    val res = authDataSource.signInWithGoogle(activityContext)
    val fbUser = res.getOrElse { return Result.failure(it) }
    val mapped = mapFirebaseUser(fbUser, 1L)
    val ensured = firestoreDataSource.ensureUserProfile(mapped).getOrDefault(mapped)
    preferences.setGuestMode(false)
    _sessionState.value = AuthSessionState.Authenticated(ensured)
    return Result.success(ensured)
  }

  override suspend fun enterGuestMode() {
    preferences.setGuestMode(true)
    _sessionState.value = AuthSessionState.Guest
  }

  override suspend fun signOut(): Result<Unit> {
    val res = authDataSource.signOut()
    if (res.isSuccess) {
      preferences.clearSessionSyncState()
      _sessionState.value = AuthSessionState.Unauthenticated
    }
    return res
  }

  override suspend fun deleteAccount(activityContext: Context): Result<Unit> {
    val current = authDataSource.currentUser()
      ?: return Result.failure(IllegalStateException("No authenticated user to delete."))
    val uid = current.uid

    // Re-authenticate with Google first so Firebase allows deletion without RECENT_LOGIN error
    val reauth = authDataSource.reauthenticateWithGoogle(activityContext)
    if (reauth.isFailure) {
      return Result.failure(reauth.exceptionOrNull() ?: IllegalStateException("Re-authentication failed."))
    }

    // Delete all Firestore profile & gameData documents while still authenticated
    val cloudDel = firestoreDataSource.deleteAllUserData(uid)
    if (cloudDel.isFailure) {
      return Result.failure(cloudDel.exceptionOrNull() ?: IllegalStateException("Failed to erase cloud data."))
    }

    // Finally delete the Firebase Auth user and clear Credential Manager state
    val authDel = authDataSource.deleteCurrentFirebaseUser()
    if (authDel.isSuccess) {
      preferences.clearSessionSyncState()
      _sessionState.value = AuthSessionState.Unauthenticated
    }
    return authDel
  }

  private fun mapFirebaseUser(user: FirebaseUser, syncVersion: Long): UserAccount =
    UserAccount(
      id = user.uid,
      uid = user.uid,
      displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Trainer",
      email = user.email.orEmpty(),
      photoUrl = user.photoUrl?.toString().orEmpty(),
      trainerName = user.displayName?.split(" ")?.firstOrNull()?.take(24).orEmpty().ifBlank { "Ashwin" },
      syncVersion = syncVersion,
    )
}

class GameSyncRepositoryImpl(
  private val remoteDataSource: CloudSaveRemoteDataSource,
  private val gameRepository: GameRepository,
  private val preferences: GamePreferencesRepository,
  private val adventureProgressRepository: AdventureProgressRepository? = null,
) : GameSyncRepository {
  private val _syncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Idle)
  override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

  override suspend fun fetchCloudSave(uid: String): Result<CloudSaveBundle?> =
    remoteDataSource.fetchCloudSave(uid)

  override suspend fun ensureUserProfileExists(account: UserAccount): Result<UserAccount> =
    remoteDataSource.ensureUserProfile(account)

  internal fun compareLocalAndCloud(
    accountUid: String,
    settings: com.example.data.prefs.GameSettings,
    localSnapshot: GameRepository.LocalSaveSnapshot?,
    localAdventure: ExplorationProgress?,
    cloudBundle: CloudSaveBundle?,
  ): SaveSyncComparison {
    if (cloudBundle == null && localSnapshot == null) return SaveSyncComparison.NO_CHANGES
    if (cloudBundle == null && localSnapshot != null) return SaveSyncComparison.LOCAL_NEWER
    if (cloudBundle != null && localSnapshot == null) return SaveSyncComparison.CLOUD_NEWER

    val local = localSnapshot ?: return SaveSyncComparison.CLOUD_NEWER
    val cloud = cloudBundle ?: return SaveSyncComparison.LOCAL_NEWER
    val sameUid = settings.syncedUid.isNotBlank() && settings.syncedUid == accountUid
    val hasLocalUncommitted =
      settings.pendingCloudSync || (settings.localRevision > settings.lastSyncedRevision)
    val lastSyncedCloudVer = settings.cloudSyncVersion
    val cloudVer = cloud.syncVersion
    val equivalent = areSavesEquivalent(local, localAdventure, cloud)

    if (!sameUid) {
      return if (equivalent) SaveSyncComparison.NO_CHANGES else SaveSyncComparison.CONFLICT
    }

    if (equivalent) {
      return SaveSyncComparison.NO_CHANGES
    }

    return when {
      cloudVer == lastSyncedCloudVer -> {
        if (hasLocalUncommitted) SaveSyncComparison.LOCAL_NEWER
        else SaveSyncComparison.CONFLICT
      }
      cloudVer > lastSyncedCloudVer -> {
        if (!hasLocalUncommitted) SaveSyncComparison.CLOUD_NEWER
        else SaveSyncComparison.CONFLICT
      }
      else -> SaveSyncComparison.CONFLICT
    }
  }

  override suspend fun pushLocalSaveToCloud(
    account: UserAccount,
    forceOverwrite: Boolean,
  ): Result<Long> {
    val snapshot = gameRepository.getFullLocalSnapshot()
      ?: return Result.success(preferences.getCurrentSettings().cloudSyncVersion)
    val adventureProgress = adventureProgressRepository?.getProgressOnce()
    _syncStatus.value = CloudSyncStatus.Syncing

    val currentSettings = preferences.getCurrentSettings()
    val revisionAtStart = currentSettings.localRevision

    val cloudFetchResult = remoteDataSource.fetchCloudSave(account.uid)
    val fetchErr = cloudFetchResult.exceptionOrNull()
    if (fetchErr != null) {
      if (fetchErr is CloudDataCorruptedException) {
        if (!forceOverwrite) {
          preferences.markPendingCloudSync(true)
          _syncStatus.value = CloudSyncStatus.Error(fetchErr.message ?: "Cloud save validation failed.")
          return Result.failure(fetchErr)
        }
      } else {
        preferences.markPendingCloudSync(true)
        _syncStatus.value =
          CloudSyncStatus.PendingOffline(fetchErr.message ?: "Waiting for network to sync")
        return Result.failure(fetchErr)
      }
    }

    val cloudBundle = cloudFetchResult.getOrNull()
    val comparison =
      compareLocalAndCloud(
        accountUid = account.uid,
        settings = currentSettings,
        localSnapshot = snapshot,
        localAdventure = adventureProgress,
        cloudBundle = cloudBundle,
      )

    if (!forceOverwrite) {
      when (comparison) {
        SaveSyncComparison.NO_CHANGES -> {
          val now = System.currentTimeMillis()
          val settledVersion = cloudBundle?.syncVersion ?: currentSettings.cloudSyncVersion
          if (cloudBundle != null) {
            preferences.recordCloudSyncSuccess(
              uid = account.uid,
              version = settledVersion,
              syncedAtMillis = now,
              syncedLocalRevision = revisionAtStart,
            )
          }
          _syncStatus.value = CloudSyncStatus.Synced(settledVersion, now)
          return Result.success(settledVersion)
        }
        SaveSyncComparison.CLOUD_NEWER,
        SaveSyncComparison.CONFLICT -> {
          val resolvedCloud =
            cloudBundle
              ?: return Result.failure(CloudDataCorruptedException("Missing cloud save bundle during conflict check."))
          val conflict =
            buildConflictInfo(
              localSnapshot = snapshot,
              localAdventure = adventureProgress,
              settings = currentSettings,
              cloudBundle = resolvedCloud,
              reason =
                if (comparison == SaveSyncComparison.CLOUD_NEWER) {
                  "Cloud Firestore has a newer save (v${resolvedCloud.syncVersion}). Review before overwriting."
                } else {
                  "Both this device and Cloud Save (v${resolvedCloud.syncVersion}) were updated since last sync."
                },
            )
          preferences.markPendingCloudSync(true)
          _syncStatus.value =
            CloudSyncStatus.Error("Sync conflict detected with Cloud Save v${resolvedCloud.syncVersion}.")
          return Result.failure(CloudSyncConflictException(conflict))
        }
        SaveSyncComparison.INVALID_SNAPSHOT -> {
          preferences.markPendingCloudSync(true)
          val msg = "Cloud snapshot is invalid or incomplete."
          val err = CloudDataCorruptedException(msg)
          _syncStatus.value = CloudSyncStatus.Error(msg)
          return Result.failure(err)
        }
        SaveSyncComparison.LOCAL_NEWER -> Unit
      }
    }

    val expectedBaseVersion: Long? = cloudBundle?.syncVersion
    val res =
      remoteDataSource.saveCloudSnapshot(
        account = account,
        trainer = snapshot.trainer,
        ownedPokemon = snapshot.ownedPokemon,
        inventory = snapshot.inventory,
        pokedexEntries = snapshot.pokedexEntries,
        expectedBaseVersion = expectedBaseVersion,
        adventureProgress = adventureProgress,
      )
    if (res.isSuccess) {
      val savedVersion = res.getOrThrow()
      val now = System.currentTimeMillis()
      preferences.recordCloudSyncSuccess(
        uid = account.uid,
        version = savedVersion,
        syncedAtMillis = now,
        syncedLocalRevision = revisionAtStart,
      )
      _syncStatus.value = CloudSyncStatus.Synced(savedVersion, now)
      return Result.success(savedVersion)
    }

    val err = res.exceptionOrNull() ?: IllegalStateException("Cloud upload failed.")
    return when (err) {
      is CloudSyncVersionConflictException -> {
        preferences.markPendingCloudSync(true)
        val refreshedCloud = remoteDataSource.fetchCloudSave(account.uid).getOrNull()
        _syncStatus.value =
          CloudSyncStatus.Error(err.message ?: "Concurrent cloud update conflict detected.")
        if (refreshedCloud != null) {
          val conflict =
            buildConflictInfo(
              localSnapshot = snapshot,
              localAdventure = adventureProgress,
              settings = currentSettings,
              cloudBundle = refreshedCloud,
              reason = "Another device updated Cloud Save to v${refreshedCloud.syncVersion} during upload.",
            )
          Result.failure(CloudSyncConflictException(conflict))
        } else {
          Result.failure(err)
        }
      }
      is CloudPayloadTooLargeException,
      is CloudDataCorruptedException -> {
        _syncStatus.value = CloudSyncStatus.Error(err.message ?: "Cloud save validation error.")
        Result.failure(err)
      }
      else -> {
        preferences.markPendingCloudSync(true)
        _syncStatus.value =
          CloudSyncStatus.PendingOffline(err.message ?: "Waiting for network to sync")
        Result.failure(err)
      }
    }
  }

  override suspend fun restoreCloudSaveToLocal(bundle: CloudSaveBundle) {
    gameRepository.restoreFromSnapshot(
      GameRepository.LocalSaveSnapshot(
        trainer = bundle.trainer,
        ownedPokemon = bundle.ownedPokemon,
        inventory = bundle.inventory,
        pokedexEntries = bundle.pokedexEntries,
      )
    )
    if (bundle.adventureProgress != null) {
      adventureProgressRepository?.restoreProgress(bundle.adventureProgress)
    } else {
      adventureProgressRepository?.resetProgress()
    }
    val now = System.currentTimeMillis()
    preferences.recordCloudSyncSuccess(
      uid = bundle.account.uid,
      version = bundle.syncVersion,
      syncedAtMillis = now,
      resetLocalDirtyState = true,
    )
    _syncStatus.value = CloudSyncStatus.Synced(bundle.syncVersion, now)
  }

  override suspend fun reconcileAfterSignIn(account: UserAccount): Result<LoginSyncOutcome> {
    return try {
      _syncStatus.value = CloudSyncStatus.Syncing
      val settings = preferences.getCurrentSettings()
      val localSnapshot = gameRepository.getFullLocalSnapshot()
      val localAdventure = adventureProgressRepository?.getProgressOnce()
      val cloudResult = remoteDataSource.fetchCloudSave(account.uid)
      val fetchErr = cloudResult.exceptionOrNull()
      if (fetchErr != null) {
        return if (fetchErr is CloudDataCorruptedException) {
          _syncStatus.value = CloudSyncStatus.Error(fetchErr.message ?: "Invalid cloud snapshot")
          Result.success(
            LoginSyncOutcome.InvalidCloudSnapshot(
              fetchErr.message ?: "Cloud save data is invalid or incomplete."
            )
          )
        } else {
          _syncStatus.value = CloudSyncStatus.PendingOffline(fetchErr.message ?: "Offline")
          Result.failure(fetchErr)
        }
      }

      val cloudBundle = cloudResult.getOrNull()
      val comparison =
        compareLocalAndCloud(
          accountUid = account.uid,
          settings = settings,
          localSnapshot = localSnapshot,
          localAdventure = localAdventure,
          cloudBundle = cloudBundle,
        )

      val outcome =
        when (comparison) {
          SaveSyncComparison.NO_CHANGES -> {
            if (cloudBundle == null) {
              _syncStatus.value = CloudSyncStatus.Idle
              LoginSyncOutcome.NoSaveYet
            } else {
              val now = System.currentTimeMillis()
              preferences.recordCloudSyncSuccess(
                uid = account.uid,
                version = cloudBundle.syncVersion,
                syncedAtMillis = now,
                resetLocalDirtyState = true,
              )
              _syncStatus.value = CloudSyncStatus.Synced(cloudBundle.syncVersion, now)
              LoginSyncOutcome.NoChanges
            }
          }
          SaveSyncComparison.LOCAL_NEWER -> {
            val pushRes = pushLocalSaveToCloud(account, forceOverwrite = false)
            val pushErr = pushRes.exceptionOrNull()
            if (pushErr != null) {
              if (pushErr is CloudSyncConflictException) {
                LoginSyncOutcome.ConflictDetected(pushErr.conflict)
              } else {
                throw pushErr
              }
            } else {
              LoginSyncOutcome.UploadedLocalToCloud
            }
          }
          SaveSyncComparison.CLOUD_NEWER -> {
            val resolvedCloud =
              cloudBundle
                ?: return Result.failure(CloudDataCorruptedException("Missing cloud save bundle."))
            restoreCloudSaveToLocal(resolvedCloud)
            LoginSyncOutcome.RestoredFromCloud
          }
          SaveSyncComparison.CONFLICT -> {
            val resolvedLocal =
              localSnapshot
                ?: return Result.failure(IllegalStateException("Missing local save snapshot during conflict."))
            val resolvedCloud =
              cloudBundle
                ?: return Result.failure(CloudDataCorruptedException("Missing cloud save bundle during conflict."))
            _syncStatus.value = CloudSyncStatus.Idle
            LoginSyncOutcome.ConflictDetected(
              buildConflictInfo(
                localSnapshot = resolvedLocal,
                localAdventure = localAdventure,
                settings = settings,
                cloudBundle = resolvedCloud,
              )
            )
          }
          SaveSyncComparison.INVALID_SNAPSHOT -> {
            _syncStatus.value = CloudSyncStatus.Error("Invalid cloud snapshot")
            LoginSyncOutcome.InvalidCloudSnapshot("Cloud save data could not be validated.")
          }
        }
      Result.success(outcome)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      _syncStatus.value = CloudSyncStatus.Error(e.message ?: "Sync error")
      Result.failure(e)
    }
  }

  override suspend fun resolveSyncConflict(
    account: UserAccount,
    conflict: SyncConflictInfo,
    resolution: SyncMergeResolution,
  ): Result<Unit> {
    return try {
      when (resolution) {
        SyncMergeResolution.USE_CLOUD -> {
          restoreCloudSaveToLocal(conflict.cloudBundle)
          Result.success(Unit)
        }
        SyncMergeResolution.UPLOAD_LOCAL -> {
          pushLocalSaveToCloud(account, forceOverwrite = true).map {}
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  override suspend fun retryPendingSyncIfNeeded(account: UserAccount): Result<Unit> {
    val settings = preferences.getCurrentSettings()
    val hasLocalDirty = settings.pendingCloudSync || (settings.localRevision > settings.lastSyncedRevision)
    if (!hasLocalDirty) return Result.success(Unit)
    return pushLocalSaveToCloud(account, forceOverwrite = false).map {}
  }

  override suspend fun deleteAllCloudData(uid: String): Result<Unit> =
    remoteDataSource.deleteAllUserData(uid)

  override suspend fun clearLocalUserProgress() {
    gameRepository.clearUserProgress()
    _syncStatus.value = CloudSyncStatus.Idle
  }

  private fun buildConflictInfo(
    localSnapshot: GameRepository.LocalSaveSnapshot,
    localAdventure: com.example.domain.model.ExplorationProgress?,
    settings: com.example.data.prefs.GameSettings,
    cloudBundle: CloudSaveBundle,
    reason: String = "Both local and cloud saves contain distinct changes.",
  ): SyncConflictInfo =
    SyncConflictInfo(
      localLastSavedAt =
        maxOf(localSnapshot.trainer.lastSavedAt, settings.localLastModifiedAt),
      localTrainerName = localSnapshot.trainer.name,
      localCaughtCount = localSnapshot.ownedPokemon.size,
      cloudBundle = cloudBundle,
      localAdventureDiscoveredCount = localAdventure?.discoveredLocationIds?.size ?: 1,
      localBadges = localSnapshot.trainer.badges,
      localCoins = localSnapshot.trainer.coins,
      localStepsWalked = localSnapshot.trainer.stepsWalked,
      lastSyncedCloudVersion = settings.cloudSyncVersion,
      localRevision = settings.localRevision,
      reason = reason,
    )

  private fun areSavesEquivalent(
    local: GameRepository.LocalSaveSnapshot,
    localAdventure: com.example.domain.model.ExplorationProgress?,
    cloud: CloudSaveBundle,
  ): Boolean {
    val lt = StoryProgressionEngine.reconcile(local.trainer)
    val ct = StoryProgressionEngine.reconcile(cloud.trainer)
    if (lt.name != ct.name ||
      lt.coins != ct.coins ||
      lt.badges != ct.badges ||
      lt.stepsWalked != ct.stepsWalked ||
      lt.battlesWon != ct.battlesWon ||
      lt.pokemonCaught != ct.pokemonCaught ||
      lt.currentZoneId != ct.currentZoneId ||
      lt.playerX != ct.playerX ||
      lt.playerY != ct.playerY ||
      lt.achievements != ct.achievements ||
      lt.unlockedRegionIds != ct.unlockedRegionIds ||
      lt.completedRegionIds != ct.completedRegionIds ||
      lt.defeatedBossIds != ct.defeatedBossIds ||
      lt.earnedBadgeIds != ct.earnedBadgeIds
    ) {
      return false
    }

    val localMons = local.ownedPokemon.map { it.copy(caughtAt = 0L) }
    val cloudMons = cloud.ownedPokemon.map { it.copy(caughtAt = 0L) }
    if (localMons != cloudMons) return false

    if (local.inventory != cloud.inventory) return false

    val localDex = local.pokedexEntries.sortedBy { it.speciesId }
    val cloudDex = cloud.pokedexEntries.sortedBy { it.speciesId }
    if (localDex != cloudDex) return false

    val defaultAdv = com.example.domain.model.ExplorationProgress(lastUpdatedAt = 0L)
    val normLocalAdv = (localAdventure ?: defaultAdv).copy(lastUpdatedAt = 0L)
    val normCloudAdv = (cloud.adventureProgress ?: defaultAdv).copy(lastUpdatedAt = 0L)
    return normLocalAdv == normCloudAdv
  }
}

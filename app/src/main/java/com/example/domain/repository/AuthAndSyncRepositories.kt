package com.example.domain.repository

import android.content.Context
import com.example.data.local.PokedexEntryEntity
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CloudSaveBundle
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.InventoryItem
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.SyncConflictInfo
import com.example.domain.model.TrainerProfile
import com.example.domain.model.UserAccount
import kotlinx.coroutines.flow.StateFlow

enum class SyncMergeResolution {
  USE_CLOUD,
  UPLOAD_LOCAL,
}

sealed interface LoginSyncOutcome {
  data object RestoredFromCloud : LoginSyncOutcome

  data object UploadedLocalToCloud : LoginSyncOutcome

  data object NoChanges : LoginSyncOutcome

  data object NoSaveYet : LoginSyncOutcome

  data class ConflictDetected(val conflict: SyncConflictInfo) : LoginSyncOutcome

  data class InvalidCloudSnapshot(val reason: String) : LoginSyncOutcome
}

interface CloudSaveRemoteDataSource {
  suspend fun ensureUserProfile(account: UserAccount): Result<UserAccount>

  suspend fun fetchCloudSave(uid: String): Result<CloudSaveBundle?>

  suspend fun saveCloudSnapshot(
    account: UserAccount,
    trainer: TrainerProfile,
    ownedPokemon: List<OwnedPokemon>,
    inventory: List<InventoryItem>,
    pokedexEntries: List<PokedexEntryEntity>,
    expectedBaseVersion: Long?,
    adventureProgress: ExplorationProgress? = null,
  ): Result<Long>

  suspend fun deleteAllUserData(uid: String): Result<Unit>
}

interface AuthRepository {
  val sessionState: StateFlow<AuthSessionState>

  suspend fun restoreSessionOnLaunch()

  suspend fun signInWithGoogle(activityContext: Context): Result<UserAccount>

  suspend fun enterGuestMode()

  suspend fun signOut(): Result<Unit>

  suspend fun deleteAccount(activityContext: Context): Result<Unit>
}

interface GameSyncRepository {
  val syncStatus: StateFlow<CloudSyncStatus>

  suspend fun fetchCloudSave(uid: String): Result<CloudSaveBundle?>

  suspend fun ensureUserProfileExists(account: UserAccount): Result<UserAccount>

  suspend fun pushLocalSaveToCloud(
    account: UserAccount,
    forceOverwrite: Boolean = false,
  ): Result<Long>

  suspend fun restoreCloudSaveToLocal(bundle: CloudSaveBundle)

  suspend fun reconcileAfterSignIn(account: UserAccount): Result<LoginSyncOutcome>

  suspend fun resolveSyncConflict(
    account: UserAccount,
    conflict: SyncConflictInfo,
    resolution: SyncMergeResolution,
  ): Result<Unit>

  suspend fun retryPendingSyncIfNeeded(account: UserAccount): Result<Unit>

  suspend fun deleteAllCloudData(uid: String): Result<Unit>

  suspend fun clearLocalUserProgress()
}

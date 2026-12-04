package com.example.domain.usecase

import android.content.Context
import com.example.domain.model.CloudDataCorruptedException
import com.example.domain.model.CloudSyncConflictException
import com.example.domain.model.SignOutOutcome
import com.example.domain.model.SyncConflictInfo
import com.example.domain.model.UserAccount
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.GameSyncRepository
import com.example.domain.repository.LoginSyncOutcome
import com.example.domain.repository.SyncMergeResolution

class RestoreAuthSessionUseCase(private val authRepository: AuthRepository) {
  suspend operator fun invoke() = authRepository.restoreSessionOnLaunch()
}

class SignInWithGoogleUseCase(
  private val authRepository: AuthRepository,
  private val syncRepository: GameSyncRepository,
) {
  suspend operator fun invoke(activityContext: Context): Result<Pair<UserAccount, LoginSyncOutcome>> {
    val authResult = authRepository.signInWithGoogle(activityContext)
    val user = authResult.getOrElse { return Result.failure(it) }
    val syncResult = syncRepository.reconcileAfterSignIn(user)
    val syncOutcome =
      syncResult.getOrElse { err ->
        if (err is CloudDataCorruptedException) {
          LoginSyncOutcome.InvalidCloudSnapshot(err.message ?: "Cloud save data is invalid or corrupted.")
        } else {
          LoginSyncOutcome.NoSaveYet
        }
      }
    return Result.success(user to syncOutcome)
  }
}

class PlayAsGuestUseCase(private val authRepository: AuthRepository) {
  suspend operator fun invoke() = authRepository.enterGuestMode()
}

class SignOutUseCase(
  private val authRepository: AuthRepository,
  private val syncRepository: GameSyncRepository,
) {
  suspend operator fun invoke(
    currentUser: UserAccount?,
    forceWithoutBackup: Boolean = false,
  ): Result<SignOutOutcome> {
    if (currentUser != null && !forceWithoutBackup) {
      val syncRes = syncRepository.pushLocalSaveToCloud(currentUser, forceOverwrite = false)
      if (syncRes.isFailure) {
        val err = syncRes.exceptionOrNull()
        val isConflict = err is CloudSyncConflictException
        val reason =
          when (err) {
            is CloudSyncConflictException ->
              "Your device has offline edits that conflict with Cloud Save (v${err.conflict.cloudBundle.syncVersion}). Resolve or sign out without backup."
            is CloudDataCorruptedException ->
              err.message ?: "Cloud snapshot validation failed; local save was kept safe."
            else ->
              err?.message ?: "Unable to reach Cloud Firestore to back up your progress."
          }
        return Result.success(SignOutOutcome.BackupFailed(reason = reason, isConflict = isConflict))
      }
    }

    val res = authRepository.signOut()
    if (res.isFailure) {
      return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Failed to sign out."))
    }
    syncRepository.clearLocalUserProgress()
    return Result.success(SignOutOutcome.SignedOutSafely)
  }
}

class DeleteAccountUseCase(
  private val authRepository: AuthRepository,
  private val syncRepository: GameSyncRepository,
) {
  suspend operator fun invoke(activityContext: Context): Result<Unit> {
    val res = authRepository.deleteAccount(activityContext)
    if (res.isSuccess) {
      syncRepository.clearLocalUserProgress()
    }
    return res
  }
}

class SyncGameProgressUseCase(private val syncRepository: GameSyncRepository) {
  suspend operator fun invoke(account: UserAccount): Result<Long> =
    syncRepository.pushLocalSaveToCloud(account)
}

class ResolveSyncConflictUseCase(private val syncRepository: GameSyncRepository) {
  suspend operator fun invoke(
    account: UserAccount,
    conflict: SyncConflictInfo,
    resolution: SyncMergeResolution,
  ): Result<Unit> = syncRepository.resolveSyncConflict(account, conflict, resolution)
}

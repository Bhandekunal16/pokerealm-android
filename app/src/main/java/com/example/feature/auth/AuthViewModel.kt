package com.example.feature.auth

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PokeRealmApp
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CloudSyncConflictException
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.SignOutBackupWarning
import com.example.domain.model.SignOutOutcome
import com.example.domain.model.SyncConflictInfo
import com.example.domain.model.UserAccount
import com.example.domain.repository.LoginSyncOutcome
import com.example.domain.repository.SyncMergeResolution
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class AuthUiState(
  val isBusy: Boolean = false,
  val busyMessage: String? = null,
  val errorMessage: String? = null,
  val statusMessage: String? = null,
  val pendingConflict: SyncConflictInfo? = null,
  val activeSyncUser: UserAccount? = null,
  val pendingSignOutBackupFailure: SignOutBackupWarning? = null,
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as PokeRealmApp
  private val authRepository = app.authRepository
  private val syncRepository = app.syncRepository
  private val signInWithGoogleUseCase = app.signInWithGoogleUseCase
  private val playAsGuestUseCase = app.playAsGuestUseCase
  private val signOutUseCase = app.signOutUseCase
  private val deleteAccountUseCase = app.deleteAccountUseCase
  private val syncGameProgressUseCase = app.syncGameProgressUseCase
  private val resolveSyncConflictUseCase = app.resolveSyncConflictUseCase

  val sessionState: StateFlow<AuthSessionState> = authRepository.sessionState
  val syncStatus: StateFlow<CloudSyncStatus> = syncRepository.syncStatus
  val isOnline: StateFlow<Boolean> = app.connectivityMonitor.isOnline

  private val _uiState = MutableStateFlow(AuthUiState())
  val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

  private var reconciledUidOnLaunch: String? = null

  init {
    viewModelScope.launch {
      sessionState.collectLatest { session ->
        if (session is AuthSessionState.Authenticated && reconciledUidOnLaunch != session.user.uid) {
          reconciledUidOnLaunch = session.user.uid
          if (isOnline.value) {
            syncRepository.reconcileAfterSignIn(session.user)
              .onSuccess { outcome ->
                handleSyncOutcome(session.user, outcome, silentIfRestored = true)
              }
          }
        }
      }
    }
    viewModelScope.launch {
      isOnline.collectLatest { online ->
        val session = sessionState.value
        if (online && session is AuthSessionState.Authenticated) {
          syncRepository.retryPendingSyncIfNeeded(session.user)
            .onFailure { err ->
              if (err is CloudSyncConflictException && _uiState.value.pendingConflict == null) {
                _uiState.value =
                  _uiState.value.copy(
                    pendingConflict = err.conflict,
                    activeSyncUser = session.user,
                  )
              }
            }
        }
      }
    }
  }

  fun signInWithGoogle(activityContext: Context) {
    if (_uiState.value.isBusy) return
    viewModelScope.launch {
      _uiState.value =
        _uiState.value.copy(
          isBusy = true,
          busyMessage = "Signing in with Google...",
          errorMessage = null,
          statusMessage = null,
        )
      signInWithGoogleUseCase(activityContext)
        .onSuccess { (user, outcome) ->
          reconciledUidOnLaunch = user.uid
          _uiState.value = _uiState.value.copy(isBusy = false, busyMessage = null)
          handleSyncOutcome(user, outcome, silentIfRestored = false)
        }
        .onFailure { err ->
          _uiState.value =
            _uiState.value.copy(
              isBusy = false,
              busyMessage = null,
              errorMessage = err.message ?: "Google sign-in failed. Please try again.",
            )
        }
    }
  }

  fun playAsGuest() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(errorMessage = null, statusMessage = null)
      playAsGuestUseCase()
    }
  }

  fun signOut(forceWithoutBackup: Boolean = false) {
    if (_uiState.value.isBusy) return
    val currentUser = (sessionState.value as? AuthSessionState.Authenticated)?.user
    viewModelScope.launch {
      _uiState.value =
        _uiState.value.copy(
          isBusy = true,
          busyMessage =
            if (forceWithoutBackup || currentUser == null) "Signing out..."
            else "Backing up & signing out...",
          errorMessage = null,
          pendingSignOutBackupFailure = null,
        )
      signOutUseCase(currentUser, forceWithoutBackup = forceWithoutBackup)
        .onSuccess { outcome ->
          when (outcome) {
            SignOutOutcome.SignedOutSafely -> {
              reconciledUidOnLaunch = null
              _uiState.value =
                AuthUiState(
                  statusMessage =
                    if (forceWithoutBackup && currentUser != null) {
                      "Signed out without cloud backup."
                    } else {
                      "Signed out safely. Cloud progress remains saved."
                    },
                )
            }
            is SignOutOutcome.BackupFailed -> {
              _uiState.value =
                _uiState.value.copy(
                  isBusy = false,
                  busyMessage = null,
                  pendingSignOutBackupFailure =
                    SignOutBackupWarning(
                      reason = outcome.reason,
                      isConflict = outcome.isConflict,
                    ),
                )
            }
          }
        }
        .onFailure { err ->
          _uiState.value =
            _uiState.value.copy(
              isBusy = false,
              busyMessage = null,
              errorMessage = err.message ?: "Failed to sign out.",
            )
        }
    }
  }

  fun retryBackupAndSignOut() {
    signOut(forceWithoutBackup = false)
  }

  fun confirmSignOutWithoutBackup() {
    signOut(forceWithoutBackup = true)
  }

  fun dismissSignOutBackupWarning() {
    _uiState.value = _uiState.value.copy(pendingSignOutBackupFailure = null)
  }

  fun deleteAccount(activityContext: Context) {
    if (_uiState.value.isBusy) return
    viewModelScope.launch {
      _uiState.value =
        _uiState.value.copy(
          isBusy = true,
          busyMessage = "Verifying Google identity & deleting account...",
          errorMessage = null,
        )
      deleteAccountUseCase(activityContext)
        .onSuccess {
          reconciledUidOnLaunch = null
          _uiState.value =
            AuthUiState(
              statusMessage = "Account and cloud save permanently deleted.",
            )
        }
        .onFailure { err ->
          _uiState.value =
            _uiState.value.copy(
              isBusy = false,
              busyMessage = null,
              errorMessage = err.message ?: "Account deletion failed.",
            )
        }
    }
  }

  fun syncNow() {
    val currentUser = (sessionState.value as? AuthSessionState.Authenticated)?.user ?: return
    viewModelScope.launch {
      _uiState.value =
        _uiState.value.copy(isBusy = true, busyMessage = "Syncing to Cloud Firestore...", errorMessage = null)
      syncGameProgressUseCase(currentUser)
        .onSuccess { version ->
          _uiState.value =
            _uiState.value.copy(
              isBusy = false,
              busyMessage = null,
              statusMessage = "Cloud save synced (v$version)!",
            )
        }
        .onFailure { err ->
          if (err is CloudSyncConflictException) {
            _uiState.value =
              _uiState.value.copy(
                isBusy = false,
                busyMessage = null,
                pendingConflict = err.conflict,
                activeSyncUser = currentUser,
              )
          } else {
            _uiState.value =
              _uiState.value.copy(
                isBusy = false,
                busyMessage = null,
                errorMessage = err.message ?: "Cloud sync queued for when you are back online.",
              )
          }
        }
    }
  }

  fun resolveConflict(resolution: SyncMergeResolution) {
    val conflict = _uiState.value.pendingConflict ?: return
    val user = _uiState.value.activeSyncUser
      ?: (sessionState.value as? AuthSessionState.Authenticated)?.user
      ?: return
    viewModelScope.launch {
      _uiState.value =
        _uiState.value.copy(isBusy = true, busyMessage = "Resolving cloud save...", pendingConflict = null)
      resolveSyncConflictUseCase(user, conflict, resolution)
        .onSuccess {
          _uiState.value =
            _uiState.value.copy(
              isBusy = false,
              busyMessage = null,
              activeSyncUser = null,
              statusMessage =
                if (resolution == SyncMergeResolution.USE_CLOUD) "Restored cloud adventure!"
                else "Uploaded local progress to cloud!",
            )
        }
        .onFailure { err ->
          _uiState.value =
            _uiState.value.copy(
              isBusy = false,
              busyMessage = null,
              errorMessage = err.message ?: "Failed to resolve save conflict.",
            )
        }
    }
  }

  fun dismissMessages() {
    _uiState.value = _uiState.value.copy(errorMessage = null, statusMessage = null)
  }

  private fun handleSyncOutcome(
    user: UserAccount,
    outcome: LoginSyncOutcome,
    silentIfRestored: Boolean,
  ) {
    when (outcome) {
      LoginSyncOutcome.RestoredFromCloud -> {
        if (!silentIfRestored) {
          _uiState.value = _uiState.value.copy(statusMessage = "Cloud adventure restored!")
        }
      }
      LoginSyncOutcome.UploadedLocalToCloud -> {
        _uiState.value = _uiState.value.copy(statusMessage = "Local progress backed up to your Google account!")
      }
      LoginSyncOutcome.NoChanges,
      LoginSyncOutcome.NoSaveYet -> Unit
      is LoginSyncOutcome.ConflictDetected -> {
        _uiState.value =
          _uiState.value.copy(
            pendingConflict = outcome.conflict,
            activeSyncUser = user,
          )
      }
      is LoginSyncOutcome.InvalidCloudSnapshot -> {
        _uiState.value =
          _uiState.value.copy(
            errorMessage = outcome.reason,
          )
      }
    }
  }
}

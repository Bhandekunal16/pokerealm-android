package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AuthSessionState
import com.example.feature.auth.AuthRestoringScreen
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.WelcomeAuthScreen
import com.example.feature.profile.SignOutBackupFailedDialog
import com.example.feature.profile.SyncConflictDialog
import com.example.ui.theme.PokeRealmTheme
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.PvpBattleViewModel

class MainActivity : ComponentActivity() {
  private val gameViewModel: GameViewModel by viewModels()
  private val adventureViewModel: AdventureViewModel by viewModels()
  private val authViewModel: AuthViewModel by viewModels()
  private val pvpBattleViewModel: PvpBattleViewModel by viewModels {
    PvpBattleViewModel.factory(applicationContext)
  }
  private val clockBroadcastObserver by lazy {
    com.example.nativefeatures.SystemClockBroadcastObserver(
      context = applicationContext,
      clockManager = (application as PokeRealmApp).gameClockManager,
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()

    setContent {
      val settings by gameViewModel.settings.collectAsStateWithLifecycle()
      val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
      val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
      val isOnline by authViewModel.isOnline.collectAsStateWithLifecycle()
      val context = LocalContext.current

      val onGoogleSignIn = remember(context, authViewModel) {
        { authViewModel.signInWithGoogle(context) }
      }

      LaunchedEffect(settings.immersiveMode) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        if (settings.immersiveMode) {
          controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
          controller.show(WindowInsetsCompat.Type.systemBars())
        }
      }

      PokeRealmTheme(darkTheme = settings.darkTheme) {
        when (val session = sessionState) {
          AuthSessionState.Restoring -> AuthRestoringScreen()
          AuthSessionState.Unauthenticated -> {
            LaunchedEffect(Unit) { gameViewModel.clearAuthSessionKey() }
            WelcomeAuthScreen(
              uiState = authUiState,
              isOnline = isOnline,
              onGoogleSignIn = onGoogleSignIn,
              onPlayAsGuest = authViewModel::playAsGuest,
              onDismissError = authViewModel::dismissMessages,
            )
          }

          AuthSessionState.Guest,
          is AuthSessionState.Authenticated -> {
            val sessionKey = when (session) {
              is AuthSessionState.Authenticated -> session.user.uid
              AuthSessionState.Guest -> "guest"
            }

            LaunchedEffect(sessionKey) { gameViewModel.onAuthSessionKeyChanged(sessionKey) }

            key(sessionKey) {
              PokeRealmRoot(
                viewModel = gameViewModel,
                adventureViewModel = adventureViewModel,
                authViewModel = authViewModel,
                pvpBattleViewModel = pvpBattleViewModel,
                sessionState = session,
                authUiState = authUiState,
              )
            }

            authUiState.pendingConflict?.let { conflict ->
              SyncConflictDialog(conflict = conflict, onChooseResolution = authViewModel::resolveConflict)
            }

            authUiState.pendingSignOutBackupFailure?.let { warning ->
              SignOutBackupFailedDialog(
                warning = warning,
                onRetryBackup = authViewModel::retryBackupAndSignOut,
                onSignOutWithoutBackup = authViewModel::confirmSignOutWithoutBackup,
                onDismiss = authViewModel::dismissSignOutBackupWarning,
              )
            }
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    clockBroadcastObserver.register()
    gameViewModel.onAppResume()
    adventureViewModel.onAppResume()
  }

  override fun onPause() {
    super.onPause()
    clockBroadcastObserver.unregister()
    gameViewModel.onAppPause()
    adventureViewModel.onAppPause()
  }
}

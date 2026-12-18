package com.example.data.firebase

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirebaseAuthDataSource(private val appContext: Context) {
  private val auth: FirebaseAuth = Firebase.auth
  private val credentialManager: CredentialManager = CredentialManager.create(appContext)

  fun currentUser(): FirebaseUser? = auth.currentUser

  fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener =
      FirebaseAuth.AuthStateListener { firebaseAuth -> trySend(firebaseAuth.currentUser) }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  /**
   * Attempts silent Credential Manager Google sign-in if the user has already authorized this app
   * and Firebase does not already have a cached session. Returns null cleanly if unavailable.
   */
  suspend fun trySilentGoogleRestore(activityContext: Context): FirebaseUser? {
    auth.currentUser?.let { return it }
    return try {
      val webClientId = appContext.getString(R.string.default_web_client_id)
      val googleIdOption =
        GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(true)
          .setServerClientId(webClientId)
          .setAutoSelectEnabled(true)
          .build()
      val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
      val result = credentialManager.getCredential(activityContext, request)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val idTokenCred = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(idTokenCred.idToken, null)
        auth.signInWithCredential(firebaseCred).await().user
      } else {
        null
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: NoCredentialException) {
      null
    } catch (_: Exception) {
      null
    }
  }

  suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
    return try {
      val firebaseCred = obtainGoogleAuthCredential(activityContext)
      val authResult = auth.signInWithCredential(firebaseCred).await()
      val user = authResult.user ?: return Result.failure(IllegalStateException("Google sign-in returned no user."))
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Result.failure(IllegalStateException("Sign-in cancelled.", e))
    } catch (e: NoCredentialException) {
      Result.failure(IllegalStateException("No Google account available on this device.", e))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun reauthenticateWithGoogle(activityContext: Context): Result<FirebaseUser> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
    return try {
      val firebaseCred = obtainGoogleAuthCredential(activityContext)
      user.reauthenticate(firebaseCred).await()
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Result.failure(IllegalStateException("Re-authentication cancelled.", e))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteCurrentFirebaseUser(): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
    return try {
      user.delete().await()
      withContext(NonCancellable) {
        try {
          credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          // Best-effort credential cache cleanup after user deletion.
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun signOut(): Result<Unit> {
    return try {
      withContext(NonCancellable) {
        try {
          credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          // Best-effort credential cache cleanup on sign-out.
        }
        auth.signOut()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private suspend fun obtainGoogleAuthCredential(activityContext: Context) =
    run {
      val webClientId = appContext.getString(R.string.default_web_client_id)
      val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
      val request = GetCredentialRequest.Builder().addCredentialOption(googleOption).build()
      val result = credentialManager.getCredential(activityContext, request)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
      } else {
        throw IllegalStateException("Unexpected credential type received from Google Sign-In.")
      }
    }
}

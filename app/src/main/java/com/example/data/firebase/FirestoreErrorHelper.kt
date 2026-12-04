package com.example.data.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject

enum class FirestoreOperationType {
  CREATE,
  UPDATE,
  DELETE,
  LIST,
  GET,
  WRITE,
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: FirestoreOperationType,
  path: String?,
  auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
  if (!BuildConfig.DEBUG) {
    Log.w(
      "FirestoreError",
      "operation=${operationType.name.lowercase()} error=${exception::class.java.simpleName}",
    )
    return
  }

  val currentUser = auth.currentUser
  val authInfo =
    JSONObject().apply {
      put("isSignedIn", currentUser != null)
      put("uidPrefix", currentUser?.uid?.take(6))
      put("emailVerified", currentUser?.isEmailVerified)
      put("isAnonymous", currentUser?.isAnonymous)
      put("providerCount", currentUser?.providerData?.size ?: 0)
    }

  val errorPayload =
    JSONObject().apply {
      put("errorType", exception::class.java.simpleName)
      put("error", exception.message ?: exception.toString())
      put("operationType", operationType.name.lowercase())
      put("path", path)
      put("authInfo", authInfo)
    }

  Log.e("FirestoreError", errorPayload.toString(), exception)
}

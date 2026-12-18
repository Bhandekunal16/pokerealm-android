package com.example.lib

import android.util.Log
import com.example.BuildConfig

object Logger {
  private const val TAG = "PokeRealmApp"

  private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")

  fun success(message: String) {
    if (BuildConfig.DEBUG) {
      Log.d(TAG, message)
    }
  }

  fun info(message: String) {
    if (BuildConfig.DEBUG) {
      Log.i(TAG, message)
    }
  }

  fun warning(message: String) {
    if (BuildConfig.DEBUG) {
      Log.w(TAG, message)
    }
  }

  fun error(message: String) {
    if (BuildConfig.DEBUG) {
      Log.e(TAG, message)
    } else {
      Log.e(TAG, sanitizeForRelease(message))
    }
  }

  fun throwableError(message: String, throwable: Throwable) {
    if (BuildConfig.DEBUG) {
      Log.e(TAG, message, throwable)
    } else {
      Log.e(TAG, "${sanitizeForRelease(message)} (${throwable::class.java.simpleName})")
    }
  }

  private fun sanitizeForRelease(message: String): String =
    EMAIL_REGEX.replace(message, "[redacted-email]")
}

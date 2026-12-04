package com.example.nativefeatures

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.example.domain.world.GameClockManager

/**
 * Lifecycle-aware observer that immediately refreshes [GameClockManager] whenever Android reports
 * a system clock change (`ACTION_TIME_CHANGED`), timezone change (`ACTION_TIMEZONE_CHANGED`), or
 * midnight date rollover (`ACTION_DATE_CHANGED`).
 *
 * Guarded against duplicate registrations and safe to unregister repeatedly.
 */
class SystemClockBroadcastObserver(
  private val context: Context,
  private val clockManager: GameClockManager,
) {
  private val appContext: Context = context.applicationContext
  private val lock = Any()
  private var registered = false

  private val receiver =
    object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        if (action in WATCHED_ACTIONS) {
          clockManager.refreshNow()
        }
      }
    }

  val isRegistered: Boolean
    get() = synchronized(lock) { registered }

  /**
   * Registers the receiver if not already registered. Returns `true` if newly registered, `false`
   * if already active (preventing duplicate receivers).
   */
  fun register(): Boolean {
    synchronized(lock) {
      if (registered) return false
      val filter =
        IntentFilter().apply {
          WATCHED_ACTIONS.forEach { addAction(it) }
        }
      ContextCompat.registerReceiver(
        appContext,
        receiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      registered = true
      return true
    }
  }

  /**
   * Unregisters the receiver if currently registered. Safe to call multiple times.
   */
  fun unregister(): Boolean {
    synchronized(lock) {
      if (!registered) return false
      runCatching { appContext.unregisterReceiver(receiver) }
      registered = false
      return true
    }
  }

  companion object {
    val WATCHED_ACTIONS: Set<String> =
      setOf(
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_DATE_CHANGED,
      )
  }
}

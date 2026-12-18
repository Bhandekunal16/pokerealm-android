package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.gameSettingsDataStore: DataStore<Preferences> by
  preferencesDataStore(
    name = "pokerealm_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
  )

data class GameSettings(
  val bgmEnabled: Boolean = true,
  val sfxEnabled: Boolean = true,
  val audioVolume: Float = 0.65f,
  val hapticsEnabled: Boolean = true,
  val notificationsEnabled: Boolean = true,
  val immersiveMode: Boolean = true,
  val sidebarCollapsed: Boolean = false,
  val darkTheme: Boolean = true,
  val isGuestMode: Boolean = false,
  val pendingCloudSync: Boolean = false,
  val cloudSyncVersion: Long = 0L,
  val lastCloudSyncAt: Long = 0L,
  val syncedUid: String = "",
  val localRevision: Long = 0L,
  val lastSyncedRevision: Long = 0L,
  val localLastModifiedAt: Long = 0L,
)

class GamePreferencesRepository(
  private val context: Context,
  private val dataStoreOverride: DataStore<Preferences>? = null,
) {
  private val dataStore: DataStore<Preferences>
    get() = dataStoreOverride ?: context.gameSettingsDataStore

  private object Keys {
    val BGM_ENABLED = booleanPreferencesKey("bgm_enabled")
    val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
    val AUDIO_VOLUME = floatPreferencesKey("audio_volume")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val IMMERSIVE_MODE = booleanPreferencesKey("immersive_mode")
    val SIDEBAR_COLLAPSED = booleanPreferencesKey("sidebar_collapsed")
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
    val PENDING_CLOUD_SYNC = booleanPreferencesKey("pending_cloud_sync")
    val CLOUD_SYNC_VERSION = longPreferencesKey("cloud_sync_version")
    val LAST_CLOUD_SYNC_AT = longPreferencesKey("last_cloud_sync_at")
    val SYNCED_UID = stringPreferencesKey("synced_uid")
    val LOCAL_REVISION = longPreferencesKey("local_revision")
    val LAST_SYNCED_REVISION = longPreferencesKey("last_synced_revision")
    val LOCAL_LAST_MODIFIED_AT = longPreferencesKey("local_last_modified_at")
  }

  val settingsFlow: Flow<GameSettings> =
    dataStore.data.map { prefs ->
      GameSettings(
        bgmEnabled = prefs[Keys.BGM_ENABLED] ?: true,
        sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
        audioVolume = prefs[Keys.AUDIO_VOLUME] ?: 0.65f,
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        immersiveMode = prefs[Keys.IMMERSIVE_MODE] ?: true,
        sidebarCollapsed = prefs[Keys.SIDEBAR_COLLAPSED] ?: false,
        darkTheme = prefs[Keys.DARK_THEME] ?: true,
        isGuestMode = prefs[Keys.IS_GUEST_MODE] ?: false,
        pendingCloudSync = prefs[Keys.PENDING_CLOUD_SYNC] ?: false,
        cloudSyncVersion = prefs[Keys.CLOUD_SYNC_VERSION] ?: 0L,
        lastCloudSyncAt = prefs[Keys.LAST_CLOUD_SYNC_AT] ?: 0L,
        syncedUid = prefs[Keys.SYNCED_UID] ?: "",
        localRevision = prefs[Keys.LOCAL_REVISION] ?: 0L,
        lastSyncedRevision = prefs[Keys.LAST_SYNCED_REVISION] ?: 0L,
        localLastModifiedAt = prefs[Keys.LOCAL_LAST_MODIFIED_AT] ?: 0L,
      )
    }

  suspend fun getCurrentSettings(): GameSettings = settingsFlow.first()

  suspend fun setBgmEnabled(enabled: Boolean) {
    dataStore.edit { it[Keys.BGM_ENABLED] = enabled }
  }

  suspend fun setSfxEnabled(enabled: Boolean) {
    dataStore.edit { it[Keys.SFX_ENABLED] = enabled }
  }

  suspend fun setAudioVolume(volume: Float) {
    dataStore.edit { it[Keys.AUDIO_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setImmersiveMode(enabled: Boolean) {
    dataStore.edit { it[Keys.IMMERSIVE_MODE] = enabled }
  }

  suspend fun setSidebarCollapsed(collapsed: Boolean) {
    dataStore.edit { it[Keys.SIDEBAR_COLLAPSED] = collapsed }
  }

  suspend fun setDarkTheme(enabled: Boolean) {
    dataStore.edit { it[Keys.DARK_THEME] = enabled }
  }

  suspend fun setGuestMode(enabled: Boolean) {
    dataStore.edit { it[Keys.IS_GUEST_MODE] = enabled }
  }

  suspend fun recordLocalModification(modifiedAtMillis: Long = System.currentTimeMillis()) {
    dataStore.edit {
      val nextRev = (it[Keys.LOCAL_REVISION] ?: 0L) + 1L
      it[Keys.LOCAL_REVISION] = nextRev
      it[Keys.LOCAL_LAST_MODIFIED_AT] = modifiedAtMillis
      it[Keys.PENDING_CLOUD_SYNC] = true
    }
  }

  suspend fun markPendingCloudSync(pending: Boolean) {
    dataStore.edit { it[Keys.PENDING_CLOUD_SYNC] = pending }
  }

  suspend fun recordCloudSyncSuccess(
    uid: String,
    version: Long,
    syncedAtMillis: Long,
    syncedLocalRevision: Long? = null,
    resetLocalDirtyState: Boolean = false,
  ) {
    dataStore.edit {
      it[Keys.IS_GUEST_MODE] = false
      it[Keys.CLOUD_SYNC_VERSION] = version
      it[Keys.LAST_CLOUD_SYNC_AT] = syncedAtMillis
      it[Keys.SYNCED_UID] = uid
      val currentRev = it[Keys.LOCAL_REVISION] ?: 0L
      if (resetLocalDirtyState) {
        it[Keys.LAST_SYNCED_REVISION] = currentRev
        it[Keys.PENDING_CLOUD_SYNC] = false
      } else {
        val acknowledgedRev = syncedLocalRevision ?: currentRev
        it[Keys.LAST_SYNCED_REVISION] = acknowledgedRev
        // Keep pendingCloudSync=true if local edits happened concurrently while upload was in-flight
        it[Keys.PENDING_CLOUD_SYNC] = currentRev > acknowledgedRev
      }
    }
  }

  suspend fun clearSessionSyncState() {
    dataStore.edit {
      it[Keys.IS_GUEST_MODE] = false
      it[Keys.PENDING_CLOUD_SYNC] = false
      it[Keys.CLOUD_SYNC_VERSION] = 0L
      it[Keys.LAST_CLOUD_SYNC_AT] = 0L
      it[Keys.SYNCED_UID] = ""
      it[Keys.LOCAL_REVISION] = 0L
      it[Keys.LAST_SYNCED_REVISION] = 0L
      it[Keys.LOCAL_LAST_MODIFIED_AT] = 0L
    }
  }
}

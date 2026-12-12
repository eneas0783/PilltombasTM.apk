package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pilltombas_prefs")

data class AppPreferences(
    val persistentLockScreenEnabled: Boolean = true,
    val repeatIntervalMinutes: Int = 5,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val fullScreenAlarmEnabled: Boolean = true,
    val usePounds: Boolean = false,
    val useMmolL: Boolean = false,
    val lastBackupAtMillis: Long? = null
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val PERSISTENT_LOCK_SCREEN = booleanPreferencesKey("persistent_lock_screen")
        val REPEAT_INTERVAL_MINUTES = intPreferencesKey("repeat_interval_minutes")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val FULL_SCREEN_ALARM = booleanPreferencesKey("full_screen_alarm")
        val USE_POUNDS = booleanPreferencesKey("use_pounds")
        val USE_MMOL_L = booleanPreferencesKey("use_mmol_l")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            persistentLockScreenEnabled = prefs[Keys.PERSISTENT_LOCK_SCREEN] ?: true,
            repeatIntervalMinutes = (prefs[Keys.REPEAT_INTERVAL_MINUTES] ?: 5).coerceAtLeast(0),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            fullScreenAlarmEnabled = prefs[Keys.FULL_SCREEN_ALARM] ?: true,
            usePounds = prefs[Keys.USE_POUNDS] ?: false,
            useMmolL = prefs[Keys.USE_MMOL_L] ?: false,
            lastBackupAtMillis = prefs[Keys.LAST_BACKUP_MILLIS]
        )
    }

    suspend fun getPreferencesOnce(): AppPreferences = preferencesFlow.first()

    suspend fun setPersistentLockScreen(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERSISTENT_LOCK_SCREEN] = enabled }
    }

    suspend fun setRepeatIntervalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.REPEAT_INTERVAL_MINUTES] = minutes.coerceAtLeast(0) }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setFullScreenAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FULL_SCREEN_ALARM] = enabled }
    }

    suspend fun setUsePounds(usePounds: Boolean) {
        context.dataStore.edit { it[Keys.USE_POUNDS] = usePounds }
    }

    suspend fun setUseMmolL(useMmolL: Boolean) {
        context.dataStore.edit { it[Keys.USE_MMOL_L] = useMmolL }
    }

    suspend fun recordBackupTimestamp(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun restoreFromBackup(prefs: AppPreferences) {
        context.dataStore.edit {
            it[Keys.PERSISTENT_LOCK_SCREEN] = prefs.persistentLockScreenEnabled
            it[Keys.REPEAT_INTERVAL_MINUTES] = prefs.repeatIntervalMinutes
            it[Keys.SOUND_ENABLED] = prefs.soundEnabled
            it[Keys.VIBRATION_ENABLED] = prefs.vibrationEnabled
            it[Keys.FULL_SCREEN_ALARM] = prefs.fullScreenAlarmEnabled
            it[Keys.USE_POUNDS] = prefs.usePounds
            it[Keys.USE_MMOL_L] = prefs.useMmolL
        }
    }
}

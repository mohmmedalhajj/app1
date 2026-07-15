package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {

    companion object {
        private val PASSCODE_HASH = stringPreferencesKey("passcode_hash")
        private val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        private val LAST_BACKUP_TIME = longPreferencesKey("last_backup_time")
        private val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        private val SELECTED_CURRENCY = stringPreferencesKey("selected_currency")

        const val DEFAULT_PASSCODE = "123456"
    }

    fun hashString(input: String): String {
        val bytes = input.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    val passcodeHashFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[PASSCODE_HASH]
    }

    val isLoggedInFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_LOGGED_IN] ?: false
    }

    val selectedCurrencyFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SELECTED_CURRENCY] ?: "YER"
    }

    val autoLockMinutesFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[AUTO_LOCK_MINUTES] ?: 5
    }

    val lastBackupTimeFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[LAST_BACKUP_TIME] ?: 0L
    }

    suspend fun saveSelectedCurrency(currency: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_CURRENCY] = currency
        }
    }

    suspend fun savePasscode(passcode: String) {
        val hash = hashString(passcode)
        context.dataStore.edit { preferences ->
            preferences[PASSCODE_HASH] = hash
        }
    }

    suspend fun setLoggedIn(loggedIn: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_LOGGED_IN] = loggedIn
        }
    }

    suspend fun saveAutoLockMinutes(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[AUTO_LOCK_MINUTES] = minutes
        }
    }

    suspend fun saveLastBackupTime(time: Long) {
        context.dataStore.edit { preferences ->
            preferences[LAST_BACKUP_TIME] = time
        }
    }

    suspend fun initializeDefaultIfNeeded() {
        context.dataStore.edit { preferences ->
            if (preferences[PASSCODE_HASH] == null) {
                preferences[PASSCODE_HASH] = hashString(DEFAULT_PASSCODE)
            }
        }
    }
}

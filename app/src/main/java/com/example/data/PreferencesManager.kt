package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.royalPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "royal_ludo_prefs")

data class AppSettings(
    val darkTheme: Boolean = true,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: String = "en",
    val country: String = PaymentRegions.COUNTRY_NEPAL
)

class PreferencesManager(context: Context) {
    private val dataStore = context.applicationContext.royalPrefsDataStore

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val LANGUAGE = stringPreferencesKey("language_code")
        val COUNTRY = stringPreferencesKey("country_code")
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            soundEnabled = prefs[Keys.SOUND] ?: true,
            musicEnabled = prefs[Keys.MUSIC] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            language = prefs[Keys.LANGUAGE] ?: "en",
            country = PaymentRegions.normalizeCountry(prefs[Keys.COUNTRY])
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setLanguage(code: String) {
        dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setCountry(country: String) {
        dataStore.edit { it[Keys.COUNTRY] = PaymentRegions.normalizeCountry(country) }
    }
}

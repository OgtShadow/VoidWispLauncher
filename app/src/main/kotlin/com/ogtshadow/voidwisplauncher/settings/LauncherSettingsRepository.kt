package com.ogtshadow.voidwisplauncher.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.launcherSettingsDataStore by preferencesDataStore(
    name = "launcher_settings"
)

data class StoredLauncherSettings(
    val aiAppKey: String?,
    val weatherAppKey: String?,
    val backgroundPatternId: String?,
    val contactsSearchEnabled: Boolean,
    val searchLearningEnabled: Boolean,
    val searchHistoryEnabled: Boolean,
    val searchEngineKey: String?
)

class LauncherSettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.launcherSettingsDataStore

    val settings = dataStore.data.map { preferences ->
        StoredLauncherSettings(
            aiAppKey = preferences[AI_APP_KEY],
            weatherAppKey = preferences[WEATHER_APP_KEY],
            backgroundPatternId = preferences[BACKGROUND_PATTERN],
            contactsSearchEnabled = preferences[CONTACTS_SEARCH_ENABLED] ?: false,
            searchLearningEnabled = preferences[SEARCH_LEARNING_ENABLED] ?: true,
            searchHistoryEnabled = preferences[SEARCH_HISTORY_ENABLED] ?: true,
            searchEngineKey = preferences[SEARCH_ENGINE_KEY]
        )
    }

    suspend fun setAiApp(stableKey: String?) {
        setString(AI_APP_KEY, stableKey)
    }

    suspend fun setWeatherApp(stableKey: String?) {
        setString(WEATHER_APP_KEY, stableKey)
    }

    suspend fun setBackgroundPattern(patternId: String) {
        dataStore.edit { preferences ->
            preferences[BACKGROUND_PATTERN] = patternId
        }
    }

    suspend fun setContactsSearchEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[CONTACTS_SEARCH_ENABLED] = enabled
        }
    }

    suspend fun setSearchLearningEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SEARCH_LEARNING_ENABLED] = enabled
        }
    }

    suspend fun setSearchHistoryEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SEARCH_HISTORY_ENABLED] = enabled
        }
    }

    suspend fun setSearchEngine(key: String) {
        setString(SEARCH_ENGINE_KEY, key)
    }

    private suspend fun setString(key: androidx.datastore.preferences.core.Preferences.Key<String>, value: String?) {
        dataStore.edit { preferences ->
            if (value == null) {
                preferences.remove(key)
            } else {
                preferences[key] = value
            }
        }
    }

    private companion object {
        val AI_APP_KEY = stringPreferencesKey("ai_app")
        val WEATHER_APP_KEY = stringPreferencesKey("weather_app")
        val BACKGROUND_PATTERN = stringPreferencesKey("background_pattern")
        val CONTACTS_SEARCH_ENABLED = booleanPreferencesKey("contacts_search_enabled")
        val SEARCH_LEARNING_ENABLED = booleanPreferencesKey("search_learning_enabled")
        val SEARCH_HISTORY_ENABLED = booleanPreferencesKey("search_history_enabled")
        val SEARCH_ENGINE_KEY = stringPreferencesKey("search_engine")
    }
}

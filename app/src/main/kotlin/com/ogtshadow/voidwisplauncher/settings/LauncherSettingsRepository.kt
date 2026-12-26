package com.ogtshadow.voidwisplauncher.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ogtshadow.voidwisplauncher.search.PermissionSource
import com.ogtshadow.voidwisplauncher.search.SearchEngine
import com.ogtshadow.voidwisplauncher.search.SearchEngineSettings
import com.ogtshadow.voidwisplauncher.search.decodeSearchEngines
import com.ogtshadow.voidwisplauncher.search.encodeSearchEngines
import com.ogtshadow.voidwisplauncher.storage.startOverWhenCorrupted
import kotlinx.coroutines.flow.map

private val Context.launcherSettingsDataStore by preferencesDataStore(
    name = "launcher_settings",
    corruptionHandler = startOverWhenCorrupted
)

data class StoredLauncherSettings(
    val aiAppKey: String?,
    val weatherAppKey: String?,
    val calendarAppKey: String?,
    val backgroundPatternId: String?,
    val enabledSources: Set<PermissionSource>,
    val shortcutsEnabled: Boolean,
    val searchLearningEnabled: Boolean,
    val searchHistoryEnabled: Boolean,
    val searchEngines: SearchEngineSettings
)

class LauncherSettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.launcherSettingsDataStore

    val settings = dataStore.data.map { preferences ->
        StoredLauncherSettings(
            aiAppKey = preferences[AI_APP_KEY],
            weatherAppKey = preferences[WEATHER_APP_KEY],
            calendarAppKey = preferences[CALENDAR_APP_KEY],
            backgroundPatternId = preferences[BACKGROUND_PATTERN],
            enabledSources = PermissionSource.entries.filterTo(mutableSetOf()) { source ->
                preferences[source.preferenceKey] ?: false
            },
            shortcutsEnabled = preferences[SHORTCUTS_ENABLED] ?: true,
            searchLearningEnabled = preferences[SEARCH_LEARNING_ENABLED] ?: true,
            searchHistoryEnabled = preferences[SEARCH_HISTORY_ENABLED] ?: true,
            searchEngines = SearchEngineSettings(
                custom = decodeSearchEngines(preferences[CUSTOM_SEARCH_ENGINES]),
                defaultKey = preferences[SEARCH_ENGINE_KEY]
            )
        )
    }

    suspend fun setAiApp(stableKey: String?) {
        setString(AI_APP_KEY, stableKey)
    }

    suspend fun setWeatherApp(stableKey: String?) {
        setString(WEATHER_APP_KEY, stableKey)
    }

    suspend fun setCalendarApp(stableKey: String?) {
        setString(CALENDAR_APP_KEY, stableKey)
    }

    suspend fun setBackgroundPattern(patternId: String) {
        dataStore.edit { preferences ->
            preferences[BACKGROUND_PATTERN] = patternId
        }
    }

    suspend fun setSourceEnabled(source: PermissionSource, enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[source.preferenceKey] = enabled
        }
    }

    suspend fun setShortcutsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SHORTCUTS_ENABLED] = enabled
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

    /** @param replacedKey skrót edytowanej wyszukiwarki; `null`, gdy dodajemy nową. */
    suspend fun saveCustomSearchEngine(engine: SearchEngine, replacedKey: String?) {
        dataStore.edit { preferences ->
            val engines = decodeSearchEngines(preferences[CUSTOM_SEARCH_ENGINES])
            val index = engines.indexOfFirst { it.key == replacedKey }
            preferences[CUSTOM_SEARCH_ENGINES] = encodeSearchEngines(
                if (index < 0) engines + engine else engines.toMutableList().also { it[index] = engine }
            )
            // Zmiana skrótu nie może po cichu zmienić domyślnej wyszukiwarki.
            if (replacedKey != null && preferences[SEARCH_ENGINE_KEY] == replacedKey) {
                preferences[SEARCH_ENGINE_KEY] = engine.key
            }
        }
    }

    suspend fun removeCustomSearchEngine(key: String) {
        dataStore.edit { preferences ->
            preferences[CUSTOM_SEARCH_ENGINES] = encodeSearchEngines(
                decodeSearchEngines(preferences[CUSTOM_SEARCH_ENGINES]).filterNot { it.key == key }
            )
            if (preferences[SEARCH_ENGINE_KEY] == key) preferences.remove(SEARCH_ENGINE_KEY)
        }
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

    private val PermissionSource.preferenceKey get() = booleanPreferencesKey(storageKey)

    private companion object {
        val AI_APP_KEY = stringPreferencesKey("ai_app")
        val WEATHER_APP_KEY = stringPreferencesKey("weather_app")
        val CALENDAR_APP_KEY = stringPreferencesKey("calendar_app")
        val BACKGROUND_PATTERN = stringPreferencesKey("background_pattern")
        val SHORTCUTS_ENABLED = booleanPreferencesKey("shortcuts_search_enabled")
        val SEARCH_LEARNING_ENABLED = booleanPreferencesKey("search_learning_enabled")
        val SEARCH_HISTORY_ENABLED = booleanPreferencesKey("search_history_enabled")
        val SEARCH_ENGINE_KEY = stringPreferencesKey("search_engine")
        val CUSTOM_SEARCH_ENGINES = stringPreferencesKey("custom_search_engines")
    }
}

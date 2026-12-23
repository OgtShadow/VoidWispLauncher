package com.ogtshadow.voidwisplauncher.settings

import android.content.Context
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
    val backgroundPatternId: String?
)

class LauncherSettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.launcherSettingsDataStore

    val settings = dataStore.data.map { preferences ->
        StoredLauncherSettings(
            aiAppKey = preferences[AI_APP_KEY],
            weatherAppKey = preferences[WEATHER_APP_KEY],
            backgroundPatternId = preferences[BACKGROUND_PATTERN]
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
    }
}

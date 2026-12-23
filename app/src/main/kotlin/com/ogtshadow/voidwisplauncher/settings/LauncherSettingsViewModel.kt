package com.ogtshadow.voidwisplauncher.settings

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LauncherBackgroundPattern(val storageId: String) {
    MINIMAL("minimal"),
    GRID("grid"),
    ORBITS("orbits");

    companion object {
        fun fromStorageId(storageId: String?): LauncherBackgroundPattern =
            entries.firstOrNull { it.storageId == storageId } ?: MINIMAL
    }
}

data class LauncherSettingsUiState(
    val aiAppKey: String? = null,
    val weatherAppKey: String? = null,
    val backgroundPattern: LauncherBackgroundPattern = LauncherBackgroundPattern.MINIMAL,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class LauncherSettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LauncherSettingsRepository(application)
    private val _uiState = MutableStateFlow(LauncherSettingsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.settings.collect { stored ->
                    _uiState.update {
                        it.copy(
                            aiAppKey = stored.aiAppKey,
                            weatherAppKey = stored.weatherAppKey,
                            backgroundPattern = LauncherBackgroundPattern.fromStorageId(
                                stored.backgroundPatternId
                            ),
                            isLoading = false
                        )
                    }
                }
            } catch (exception: IOException) {
                Log.e(TAG, "Unable to read launcher settings", exception)
                showStorageError()
            }
        }
    }

    fun setAiApp(app: LauncherApp?) {
        saveSetting { repository.setAiApp(app?.stableKey) }
    }

    fun setWeatherApp(app: LauncherApp?) {
        saveSetting { repository.setWeatherApp(app?.stableKey) }
    }

    fun setBackgroundPattern(pattern: LauncherBackgroundPattern) {
        saveSetting { repository.setBackgroundPattern(pattern.storageId) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun saveSetting(save: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                save()
            } catch (exception: IOException) {
                Log.e(TAG, "Unable to save launcher settings", exception)
                showStorageError()
            }
        }
    }

    private fun showStorageError() {
        val message = getApplication<Application>().getString(R.string.settings_storage_error)
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }

    private companion object {
        const val TAG = "LauncherSettingsVM"
    }
}

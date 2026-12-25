package com.ogtshadow.voidwisplauncher.settings

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.contacts.ContactsPermissionDenial
import com.ogtshadow.voidwisplauncher.contacts.ContactsSearchState
import com.ogtshadow.voidwisplauncher.contacts.contactsPermissionDenialAfterRequest
import com.ogtshadow.voidwisplauncher.contacts.contactsSearchState
import com.ogtshadow.voidwisplauncher.search.SearchEngine
import com.ogtshadow.voidwisplauncher.search.SearchEngineSettings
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
    val contactsSearchEnabled: Boolean = false,
    val searchLearningEnabled: Boolean = true,
    val searchHistoryEnabled: Boolean = true,
    val searchEngines: SearchEngineSettings = SearchEngineSettings(),
    val contactsPermissionGranted: Boolean = false,
    val contactsPermissionDenial: ContactsPermissionDenial = ContactsPermissionDenial.NONE,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val contactsSearchState: ContactsSearchState
        get() = contactsSearchState(contactsSearchEnabled, contactsPermissionGranted)
}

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
                            contactsSearchEnabled = stored.contactsSearchEnabled,
                            searchLearningEnabled = stored.searchLearningEnabled,
                            searchHistoryEnabled = stored.searchHistoryEnabled,
                            searchEngines = stored.searchEngines,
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

    fun setContactsSearchEnabled(enabled: Boolean) {
        saveSetting { repository.setContactsSearchEnabled(enabled) }
    }

    fun setSearchLearningEnabled(enabled: Boolean) {
        saveSetting { repository.setSearchLearningEnabled(enabled) }
    }

    fun setSearchHistoryEnabled(enabled: Boolean) {
        saveSetting { repository.setSearchHistoryEnabled(enabled) }
    }

    fun setSearchEngine(engine: SearchEngine) {
        saveSetting { repository.setSearchEngine(engine.key) }
    }

    fun saveCustomSearchEngine(engine: SearchEngine, replacedKey: String?) {
        saveSetting { repository.saveCustomSearchEngine(engine, replacedKey) }
    }

    fun removeCustomSearchEngine(engine: SearchEngine) {
        saveSetting { repository.removeCustomSearchEngine(engine.key) }
    }

    /** Stan zgody sprawdzany przy każdym powrocie do launchera — zgodę można odebrać w systemie. */
    fun updateContactsPermission(granted: Boolean) {
        _uiState.update {
            it.copy(
                contactsPermissionGranted = granted,
                contactsPermissionDenial = if (granted) {
                    ContactsPermissionDenial.NONE
                } else {
                    it.contactsPermissionDenial
                }
            )
        }
    }

    /** Odpowiedź na prośbę z przełącznika: zgoda włącza wyszukiwanie, odmowa zostawia je wyłączone. */
    fun onContactsPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
        _uiState.update {
            it.copy(
                contactsPermissionGranted = granted,
                contactsPermissionDenial = contactsPermissionDenialAfterRequest(
                    granted,
                    shouldShowRationale
                )
            )
        }
        if (granted) setContactsSearchEnabled(true)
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

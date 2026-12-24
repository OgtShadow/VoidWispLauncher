package com.ogtshadow.voidwisplauncher.apps

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.search.SearchActionsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppsUiState(
    val apps: List<LauncherApp> = emptyList(),
    val frequentApps: List<LauncherApp> = emptyList(),
    val otherApps: List<LauncherApp> = emptyList(),
    val hiddenApps: List<LauncherApp> = emptyList(),
    val appTags: Map<String, List<String>> = emptyMap(),
    val usageAccessGranted: Boolean = false,
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val errorMessage: String? = null
)

class AppsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LauncherAppsRepository(application)
    private val searchActionsRepository = SearchActionsRepository(application)
    private val _uiState = MutableStateFlow(AppsUiState())
    val uiState = _uiState.asStateFlow()
    private var refreshJob: Job? = null

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: android.os.UserHandle) = refreshApps()

        override fun onPackageChanged(packageName: String, user: android.os.UserHandle) = refreshApps()

        override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) = refreshApps()

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: android.os.UserHandle,
            replacing: Boolean
        ) = refreshApps()

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: android.os.UserHandle,
            replacing: Boolean
        ) = refreshApps()
    }

    init {
        repository.registerCallback(callback, Handler(Looper.getMainLooper()))
        refreshApps()
    }

    override fun onCleared() {
        repository.unregisterCallback(callback)
        super.onCleared()
    }

    fun refreshApps() {
        refreshJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        refreshJob = viewModelScope.launch {
            try {
                val (apps, groupState) = withContext(Dispatchers.IO) {
                    val apps = repository.loadApps()
                    apps to repository.loadAppGroups(apps)
                }
                val appTags = withContext(Dispatchers.IO) {
                    repository.loadAppTags(apps)
                }
                _uiState.update {
                    it.copy(
                        apps = apps,
                        frequentApps = groupState.frequentApps,
                        otherApps = groupState.otherApps,
                        hiddenApps = groupState.hiddenApps,
                        appTags = appTags,
                        usageAccessGranted = groupState.usageAccessGranted,
                        isLoading = false
                    )
                }
            } catch (exception: SecurityException) {
                Log.e(TAG, "Unable to read launcher activities", exception)
                showError(R.string.apps_load_error)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setAppGroupOverride(app: LauncherApp, override: AppGroupOverride) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.setAppGroupOverride(app, override)
            }
            refreshApps()
        }
    }

    fun refreshUsageAccess() {
        refreshApps()
    }

    fun setAppTags(app: LauncherApp, tags: List<String>) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.setAppTags(app, tags)
            }
            refreshApps()
        }
    }

    fun clearSearchQuery() {
        setSearchQuery("")
    }

    fun searchWithAi(targetPackage: String?) {
        performSearchAction(R.string.ai_unavailable) { query ->
            searchActionsRepository.searchWithAi(query, targetPackage)
        }
    }

    fun shareSearchQuery() {
        performSearchAction(R.string.share_unavailable) { query ->
            searchActionsRepository.shareText(query)
        }
    }

    fun searchGoogle() {
        performSearchAction(R.string.google_unavailable) { query ->
            searchActionsRepository.searchGoogle(query)
        }
    }

    fun searchPlayStore() {
        performSearchAction(R.string.play_store_unavailable) { query ->
            searchActionsRepository.searchPlayStore(query)
        }
    }

    fun launchApp(app: LauncherApp) {
        try {
            repository.launchApp(app)
            _uiState.update { it.copy(searchQuery = "") }
        } catch (exception: ActivityNotFoundException) {
            Log.e(TAG, "Launcher activity is no longer available: ${app.stableKey}", exception)
            showError(R.string.app_launch_error)
        } catch (exception: SecurityException) {
            Log.e(TAG, "Permission denied while launching ${app.stableKey}", exception)
            showError(R.string.app_launch_error)
        }
    }

    fun showAppDetails(app: LauncherApp) {
        try {
            repository.showAppDetails(app)
        } catch (exception: ActivityNotFoundException) {
            Log.e(TAG, "Unable to open app details for ${app.stableKey}", exception)
            showError(R.string.app_info_error)
        } catch (exception: SecurityException) {
            Log.e(TAG, "Permission denied while opening app details for ${app.stableKey}", exception)
            showError(R.string.app_info_error)
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun showError(messageResource: Int) {
        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = getApplication<Application>().getString(messageResource)
            )
        }
    }

    private inline fun performSearchAction(
        errorMessageResource: Int,
        action: (String) -> Unit
    ) {
        val query = _uiState.value.searchQuery
        if (query.isBlank()) return

        try {
            action(query)
            clearSearchQuery()
        } catch (exception: ActivityNotFoundException) {
            Log.e(TAG, "No activity available for search action", exception)
            showError(errorMessageResource)
        } catch (exception: SecurityException) {
            Log.e(TAG, "Permission denied for search action", exception)
            showError(errorMessageResource)
        }
    }

    private companion object {
        const val TAG = "AppsViewModel"
    }
}

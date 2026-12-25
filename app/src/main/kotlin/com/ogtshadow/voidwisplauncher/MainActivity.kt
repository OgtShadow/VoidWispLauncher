package com.ogtshadow.voidwisplauncher

import android.Manifest
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import com.ogtshadow.voidwisplauncher.apps.AppsViewModel
import com.ogtshadow.voidwisplauncher.contacts.ContactsToggleAction
import com.ogtshadow.voidwisplauncher.contacts.contactsToggleAction
import com.ogtshadow.voidwisplauncher.dock.DockViewModel
import com.ogtshadow.voidwisplauncher.home.HomeScreen
import com.ogtshadow.voidwisplauncher.home.HomeViewModel
import com.ogtshadow.voidwisplauncher.search.SearchActionsRepository
import com.ogtshadow.voidwisplauncher.settings.LauncherSettingsViewModel
import com.ogtshadow.voidwisplauncher.weather.WeatherViewModel
import com.ogtshadow.voidwisplauncher.weather.weatherSearchSummary

class MainActivity : ComponentActivity() {
    private val appsViewModel: AppsViewModel by viewModels()
    private val dockViewModel: DockViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()
    private val settingsViewModel: LauncherSettingsViewModel by viewModels()
    private val weatherViewModel: WeatherViewModel by viewModels()
    private val screenOnReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                weatherViewModel.refreshCurrent()
            }
        }
    }

    private val weatherLocationRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        weatherViewModel.refreshCurrent()
    }

    private val homeRoleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        updateHomeRoleState()
    }

    private val contactsPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        settingsViewModel.onContactsPermissionResult(
            granted = granted,
            shouldShowRationale = shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)
        )
    }

    // Ustawienia aplikacji otwierane są tylko z przełącznika kontaktów: zgoda udzielona tam włącza
    // wyszukiwanie kontaktów, tak jak zgoda z okna systemowego.
    private val contactsAppSettingsRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val granted = hasContactsPermission()
        settingsViewModel.updateContactsPermission(granted)
        if (granted) settingsViewModel.setContactsSearchEnabled(true)
    }

    private val usageAccessRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        appsViewModel.refreshUsageAccess()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        updateHomeRoleState()

        setContent {
            val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            val appsUiState by appsViewModel.uiState.collectAsStateWithLifecycle()
            val dockUiState by dockViewModel.uiState.collectAsStateWithLifecycle()
            val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            val weatherUiState by weatherViewModel.state.collectAsStateWithLifecycle()
            val searchUiState by appsViewModel.searchUiState.collectAsStateWithLifecycle()
            val searchMemory by appsViewModel.searchMemory.collectAsStateWithLifecycle()
            val aiAppPackage = if (settingsUiState.aiAppKey == null) {
                appsUiState.apps.firstOrNull {
                    it.componentName.packageName == SearchActionsRepository.DEFAULT_AI_PACKAGE
                }?.componentName?.packageName
            } else {
                appsUiState.apps.firstOrNull {
                    it.stableKey == settingsUiState.aiAppKey
                }?.componentName?.packageName
            }
            val weatherApp = settingsUiState.weatherAppKey?.let { selectedKey ->
                appsUiState.apps.firstOrNull { it.stableKey == selectedKey }
            }
            val weatherSummary = weatherSearchSummary(weatherUiState.widget)
            LaunchedEffect(settingsUiState.searchEngines) {
                appsViewModel.setSearchEngines(settingsUiState.searchEngines)
            }
            LaunchedEffect(aiAppPackage) { appsViewModel.setAiTargetPackage(aiAppPackage) }
            LaunchedEffect(weatherSummary) { appsViewModel.setWeatherSummary(weatherSummary) }
            LaunchedEffect(
                settingsUiState.isLoading,
                settingsUiState.searchLearningEnabled,
                settingsUiState.searchHistoryEnabled
            ) {
                // Przed wczytaniem ustawień nie wiadomo, czy wolno się uczyć — ani czy kasować.
                if (!settingsUiState.isLoading) {
                    appsViewModel.setSearchMemoryEnabled(
                        learning = settingsUiState.searchLearningEnabled,
                        history = settingsUiState.searchHistoryEnabled
                    )
                }
            }
            LaunchedEffect(settingsUiState.contactsSearchState) {
                appsViewModel.setContactsSearchState(settingsUiState.contactsSearchState)
            }
            LaunchedEffect(appsUiState.apps, appsUiState.isLoading, appsUiState.packagesRevision) {
                dockViewModel.updateApps(
                    apps = appsUiState.apps,
                    isLoading = appsUiState.isLoading,
                    packagesRevision = appsUiState.packagesRevision
                )
            }
            BackHandler(onBack = {})
            HomeScreen(
                ownPackageName = packageName,
                uiState = uiState,
                appsUiState = appsUiState,
                dockUiState = dockUiState,
                settingsUiState = settingsUiState,
                weatherUiState = weatherUiState,
                searchUiState = searchUiState,
                onRequestHomeRole = ::requestHomeRole,
                onLaunchApp = appsViewModel::launchApp,
                onShowAppDetails = appsViewModel::showAppDetails,
                onSetAppGroup = appsViewModel::setAppGroupOverride,
                onSetAppTags = appsViewModel::setAppTags,
                onPlaceAppInDock = dockViewModel::placeApp,
                onRemoveAppFromDock = dockViewModel::removeApp,
                onSearchQueryChange = appsViewModel::setSearchQuery,
                canPasteQuery = appsViewModel::canPasteSearchQuery,
                onPasteQuery = appsViewModel::pasteSearchQuery,
                onRunSearchAction = appsViewModel::runSearchAction,
                onSubmitSearch = appsViewModel::submitSearch,
                onRunSearchResult = appsViewModel::runSearchResult,
                loadContactPhones = appsViewModel::contactPhones,
                onContactAction = appsViewModel::runContactAction,
                onShowAlarms = homeViewModel::showAlarms,
                onOpenCalendar = homeViewModel::openCalendar,
                onOpenWeatherApp = {
                    when {
                        settingsUiState.weatherAppKey == null ->
                            homeViewModel.showWeatherAppNotSelected()
                        weatherApp == null -> homeViewModel.showWeatherAppUnavailable()
                        else -> appsViewModel.launchApp(weatherApp)
                    }
                },
                onOpenWallpaperPicker = homeViewModel::openWallpaperPicker,
                onSelectCurrentWeather = weatherViewModel::selectCurrent,
                onSelectWeatherFavorite = weatherViewModel::selectFavorite,
                onRemoveWeatherFavorite = weatherViewModel::removeFavorite,
                onSearchWeatherLocations = weatherViewModel::search,
                onAddWeatherFavorite = weatherViewModel::addFavorite,
                onRequestWeatherLocation = {
                    weatherLocationRequest.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                },
                onOpenUsageAccess = {
                    usageAccessRequest.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                },
                onSetWeatherLocationNameEnabled = weatherViewModel::setLocationNameEnabled,
                onSetAiApp = settingsViewModel::setAiApp,
                onSetWeatherApp = settingsViewModel::setWeatherApp,
                onSetBackgroundPattern = settingsViewModel::setBackgroundPattern,
                onToggleContactsSearch = ::toggleContactsSearch,
                onOpenAppSettings = ::openContactsAppSettings,
                searchMemory = searchMemory,
                onSetSearchLearningEnabled = settingsViewModel::setSearchLearningEnabled,
                onSetSearchHistoryEnabled = settingsViewModel::setSearchHistoryEnabled,
                onClearSearchMemory = appsViewModel::clearSearchMemory,
                onSetSearchEngine = settingsViewModel::setSearchEngine,
                onSaveSearchEngine = settingsViewModel::saveCustomSearchEngine,
                onRemoveSearchEngine = settingsViewModel::removeCustomSearchEngine,
                onDismissError = appsViewModel::dismissError,
                onDismissHomeError = homeViewModel::dismissError,
                onDismissDockError = dockViewModel::dismissError,
                onDismissSettingsError = settingsViewModel::dismissError
            )
        }
    }

    override fun onStart() {
        super.onStart()
        homeViewModel.startClockUpdates()
        ContextCompat.registerReceiver(
            this,
            screenOnReceiver,
            IntentFilter(Intent.ACTION_SCREEN_ON),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onResume() {
        super.onResume()
        weatherViewModel.refreshCurrent()
        appsViewModel.refreshUsageAccess()
        settingsViewModel.updateContactsPermission(hasContactsPermission())
    }

    override fun onStop() {
        unregisterReceiver(screenOnReceiver)
        homeViewModel.stopClockUpdates()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        homeViewModel.onHomeIntent()
        appsViewModel.clearSearchQuery()
        updateHomeRoleState()
    }

    private fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    private fun toggleContactsSearch() {
        val settings = settingsViewModel.uiState.value
        when (
            contactsToggleAction(
                enabled = settings.contactsSearchEnabled,
                permissionGranted = hasContactsPermission(),
                denial = settings.contactsPermissionDenial
            )
        ) {
            ContactsToggleAction.DISABLE -> settingsViewModel.setContactsSearchEnabled(false)
            ContactsToggleAction.ENABLE -> settingsViewModel.setContactsSearchEnabled(true)
            ContactsToggleAction.REQUEST_PERMISSION ->
                contactsPermissionRequest.launch(Manifest.permission.READ_CONTACTS)
            ContactsToggleAction.OPEN_APP_SETTINGS -> openContactsAppSettings()
        }
    }

    private fun openContactsAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        try {
            contactsAppSettingsRequest.launch(intent)
        } catch (exception: ActivityNotFoundException) {
            Log.w(TAG, "App details settings unavailable", exception)
        }
    }

    private fun requestHomeRole() {
        val roleManager = getSystemService(RoleManager::class.java)
        if (roleManager == null || !roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            homeViewModel.updateHomeRole(isAvailable = false, isHeld = false)
            return
        }

        if (roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
            updateHomeRoleState()
            return
        }

        homeRoleRequest.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
    }

    private fun updateHomeRoleState() {
        val roleManager = getSystemService(RoleManager::class.java)
        val isAvailable = roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) == true
        val isHeld = isAvailable && roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        homeViewModel.updateHomeRole(isAvailable = isAvailable, isHeld = isHeld)
    }

    private companion object {
        const val TAG = "MainActivity"
    }
}

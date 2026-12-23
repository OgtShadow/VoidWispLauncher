package com.ogtshadow.voidwisplauncher

import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogtshadow.voidwisplauncher.apps.AppsViewModel
import com.ogtshadow.voidwisplauncher.dock.DockViewModel
import com.ogtshadow.voidwisplauncher.home.HomeScreen
import com.ogtshadow.voidwisplauncher.home.HomeViewModel

class MainActivity : ComponentActivity() {
    private val appsViewModel: AppsViewModel by viewModels()
    private val dockViewModel: DockViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()

    private val homeRoleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        updateHomeRoleState()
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
            LaunchedEffect(appsUiState.apps, appsUiState.isLoading) {
                dockViewModel.updateApps(appsUiState.apps, appsUiState.isLoading)
            }
            BackHandler(onBack = {})
            HomeScreen(
                uiState = uiState,
                appsUiState = appsUiState,
                dockUiState = dockUiState,
                onRequestHomeRole = ::requestHomeRole,
                onLaunchApp = appsViewModel::launchApp,
                onShowAppDetails = appsViewModel::showAppDetails,
                onPlaceAppInDock = dockViewModel::placeApp,
                onRemoveAppFromDock = dockViewModel::removeApp,
                onSearchQueryChange = appsViewModel::setSearchQuery,
                onSearchWithGemini = appsViewModel::searchWithGemini,
                onSearchGoogle = appsViewModel::searchGoogle,
                onSearchPlayStore = appsViewModel::searchPlayStore,
                onShareSearchQuery = appsViewModel::shareSearchQuery,
                onShowAlarms = homeViewModel::showAlarms,
                onOpenCalendar = homeViewModel::openCalendar,
                onDismissError = appsViewModel::dismissError,
                onDismissHomeError = homeViewModel::dismissError,
                onDismissDockError = dockViewModel::dismissError
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        homeViewModel.onHomeIntent()
        appsViewModel.clearSearchQuery()
        updateHomeRoleState()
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
}

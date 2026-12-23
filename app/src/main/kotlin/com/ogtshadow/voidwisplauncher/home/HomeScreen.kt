package com.ogtshadow.voidwisplauncher.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.AppsUiState
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.apps.LauncherAppsList
import com.ogtshadow.voidwisplauncher.apps.LauncherLetterIndex
import com.ogtshadow.voidwisplauncher.apps.filterLauncherApps
import com.ogtshadow.voidwisplauncher.dock.DockPager
import com.ogtshadow.voidwisplauncher.dock.DockUiState
import com.ogtshadow.voidwisplauncher.settings.LauncherBackgroundPattern
import com.ogtshadow.voidwisplauncher.settings.LauncherSettingsScreen
import com.ogtshadow.voidwisplauncher.settings.LauncherSettingsUiState
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherBackground
import com.ogtshadow.voidwisplauncher.ui.theme.VoidWispTheme
import kotlinx.coroutines.delay

private val expandedHeaderHeight = 176.dp
private val collapsedHeaderHeight = 84.dp
private val thumbZoneHeight = 112.dp
private val searchPullThreshold = 72.dp
private val oledPixelOffsets = listOf(
    IntOffset.Zero,
    IntOffset(2, 0),
    IntOffset(2, 2),
    IntOffset(0, 2),
    IntOffset(-2, 2),
    IntOffset(-2, 0),
    IntOffset(-2, -2),
    IntOffset(0, -2),
    IntOffset(2, -2)
)
private const val oledPixelShiftIntervalMillis = 5 * 60 * 1000L

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    appsUiState: AppsUiState,
    dockUiState: DockUiState,
    settingsUiState: LauncherSettingsUiState,
    onRequestHomeRole: () -> Unit,
    onLaunchApp: (LauncherApp) -> Unit,
    onShowAppDetails: (LauncherApp) -> Unit,
    onPlaceAppInDock: (LauncherApp, Int) -> Unit,
    onRemoveAppFromDock: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchWithAi: () -> Unit,
    onSearchGoogle: () -> Unit,
    onSearchPlayStore: () -> Unit,
    onShareSearchQuery: () -> Unit,
    onShowAlarms: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeatherApp: () -> Unit,
    onSetAiApp: (LauncherApp?) -> Unit,
    onSetWeatherApp: (LauncherApp?) -> Unit,
    onSetBackgroundPattern: (LauncherBackgroundPattern) -> Unit,
    onDismissError: () -> Unit,
    onDismissHomeError: () -> Unit,
    onDismissDockError: () -> Unit,
    onDismissSettingsError: () -> Unit
) {
    var oledPixelShiftIndex by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(oledPixelShiftIntervalMillis)
                oledPixelShiftIndex = (oledPixelShiftIndex + 1) % oledPixelOffsets.size
            }
        }
    }
    val oledPixelOffset = oledPixelOffsets[oledPixelShiftIndex]
    var settingsOpen by remember { mutableStateOf(false) }

    VoidWispTheme {
        key(uiState.homeIntentId) {
            if (settingsOpen) {
                LauncherSettingsScreen(
                    settings = settingsUiState,
                    apps = appsUiState.apps,
                    isDefaultHome = uiState.isDefaultHome,
                    isHomeRoleAvailable = uiState.isHomeRoleAvailable,
                    onBack = { settingsOpen = false },
                    onRequestHomeRole = onRequestHomeRole,
                    onSetAiApp = onSetAiApp,
                    onSetWeatherApp = onSetWeatherApp,
                    onSetBackgroundPattern = onSetBackgroundPattern,
                    onDismissError = onDismissSettingsError
                )
            } else {
                HomeContent(
                    homeUiState = uiState,
                    appsUiState = appsUiState,
                    dockUiState = dockUiState,
                    backgroundPattern = settingsUiState.backgroundPattern,
                    onRequestHomeRole = onRequestHomeRole,
                    onLaunchApp = onLaunchApp,
                    onShowAppDetails = onShowAppDetails,
                    onPlaceAppInDock = onPlaceAppInDock,
                    onRemoveAppFromDock = onRemoveAppFromDock,
                    onSearchQueryChange = onSearchQueryChange,
                    onSearchWithAi = onSearchWithAi,
                    onSearchGoogle = onSearchGoogle,
                    onSearchPlayStore = onSearchPlayStore,
                    onShareSearchQuery = onShareSearchQuery,
                    onShowAlarms = onShowAlarms,
                    onOpenCalendar = onOpenCalendar,
                    onOpenWeatherApp = onOpenWeatherApp,
                    onOpenSettings = { settingsOpen = true },
                    onDismissError = onDismissError,
                    onDismissHomeError = onDismissHomeError,
                    onDismissDockError = onDismissDockError,
                    oledPixelOffset = oledPixelOffset
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    homeUiState: HomeUiState,
    appsUiState: AppsUiState,
    dockUiState: DockUiState,
    backgroundPattern: LauncherBackgroundPattern,
    onRequestHomeRole: () -> Unit,
    onLaunchApp: (LauncherApp) -> Unit,
    onShowAppDetails: (LauncherApp) -> Unit,
    onPlaceAppInDock: (LauncherApp, Int) -> Unit,
    onRemoveAppFromDock: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchWithAi: () -> Unit,
    onSearchGoogle: () -> Unit,
    onSearchPlayStore: () -> Unit,
    onShareSearchQuery: () -> Unit,
    onShowAlarms: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeatherApp: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissError: () -> Unit,
    onDismissHomeError: () -> Unit,
    onDismissDockError: () -> Unit,
    oledPixelOffset: IntOffset
) {
    val listState = rememberLazyListState()
    val filteredApps = remember(appsUiState.apps, appsUiState.searchQuery) {
        filterLauncherApps(appsUiState.apps, appsUiState.searchQuery, LauncherApp::label)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val isKeyboardVisible = WindowInsets.ime.getBottom(density) > 0
    val collapseRangePx = with(density) {
        (expandedHeaderHeight - collapsedHeaderHeight).toPx()
    }
    val searchPullThresholdPx = with(density) { searchPullThreshold.toPx() }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }
    var pullDownDistancePx by remember { mutableFloatStateOf(0f) }
    var searchGestureTriggered by remember { mutableStateOf(false) }
    var searchFocusRequest by remember { mutableIntStateOf(0) }
    var appBeingAddedToDock by remember { mutableStateOf<LauncherApp?>(null) }

    LaunchedEffect(appsUiState.searchQuery) {
        listState.scrollToItem(0)
    }

    val nestedScrollConnection = remember(listState, collapseRangePx, searchPullThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                val deltaY = available.y
                if (
                    deltaY > 0f &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                ) {
                    pullDownDistancePx += deltaY
                    if (pullDownDistancePx >= searchPullThresholdPx && !searchGestureTriggered) {
                        searchGestureTriggered = true
                        searchFocusRequest++
                    }
                } else if (deltaY < 0f) {
                    pullDownDistancePx = 0f
                    searchGestureTriggered = false
                }

                val previousOffset = headerOffsetPx
                headerOffsetPx = (headerOffsetPx + deltaY).coerceIn(-collapseRangePx, 0f)
                return androidx.compose.ui.geometry.Offset(
                    x = 0f,
                    y = headerOffsetPx - previousOffset
                )
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                pullDownDistancePx = 0f
                searchGestureTriggered = false
                return Velocity.Zero
            }
        }
    }

    val headerHeight = with(density) {
        (expandedHeaderHeight.toPx() + headerOffsetPx)
            .coerceIn(collapsedHeaderHeight.toPx(), expandedHeaderHeight.toPx())
            .toDp()
    }
    val collapsedFraction = (-headerOffsetPx / collapseRangePx).coerceIn(0f, 1f)

    LaunchedEffect(Unit) {
        keyboardController?.hide()
    }
    LaunchedEffect(searchFocusRequest) {
        if (searchFocusRequest > 0) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    LaunchedEffect(appsUiState.errorMessage) {
        val message = appsUiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissError()
    }
    LaunchedEffect(homeUiState.errorMessage) {
        val message = homeUiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissHomeError()
    }
    LaunchedEffect(dockUiState.errorMessage) {
        val message = dockUiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissDockError()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        LauncherBackground(
            pattern = backgroundPattern,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .offset { oledPixelOffset }
                .nestedScroll(nestedScrollConnection)
        ) {
            LauncherHeader(
                homeUiState = homeUiState,
                height = headerHeight,
                collapsedFraction = collapsedFraction,
                onRequestHomeRole = onRequestHomeRole,
                onShowAlarms = onShowAlarms,
                onOpenCalendar = onOpenCalendar,
                onOpenWeatherApp = onOpenWeatherApp
            )

            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LauncherAppsList(
                        apps = filteredApps,
                        isLoading = appsUiState.isLoading,
                        emptyMessage = stringResource(
                            if (appsUiState.searchQuery.isBlank()) {
                                R.string.no_launcher_apps
                            } else {
                                R.string.no_matching_apps
                            }
                        ),
                        listState = listState,
                        onLaunchApp = { app ->
                            onLaunchApp(app)
                            keyboardController?.hide()
                        },
                        onAddToDock = { app ->
                            appBeingAddedToDock = app
                            keyboardController?.hide()
                        },
                        onShowAppDetails = onShowAppDetails
                    )

                    if (filteredApps.isNotEmpty()) {
                        LauncherLetterIndex(
                            apps = filteredApps,
                            listState = listState,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    }
                }

                SearchField(
                    query = appsUiState.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    focusRequester = focusRequester
                )

                if (appsUiState.searchQuery.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = {
                            onSearchWithAi()
                            keyboardController?.hide()
                        }) {
                            Text(stringResource(R.string.search_with_ai))
                        }
                        TextButton(onClick = {
                            onSearchGoogle()
                            keyboardController?.hide()
                        }) {
                            Text(stringResource(R.string.search_google))
                        }
                        TextButton(onClick = {
                            onSearchPlayStore()
                            keyboardController?.hide()
                        }) {
                            Text(stringResource(R.string.search_play_store))
                        }
                        TextButton(onClick = {
                            onShareSearchQuery()
                            keyboardController?.hide()
                        }) {
                            Text(stringResource(R.string.share_search_text))
                        }
                    }
                }

            }

            if (
                appBeingAddedToDock != null ||
                (appsUiState.searchQuery.isBlank() && !isKeyboardVisible)
            ) {
                DockPager(
                    slots = dockUiState.slots,
                    icons = dockUiState.icons,
                    placingApp = appBeingAddedToDock,
                    onLaunchApp = onLaunchApp,
                    onRemoveApp = onRemoveAppFromDock,
                    onMoveApp = onPlaceAppInDock,
                    onSelectPlacement = { slot ->
                        appBeingAddedToDock?.let { app ->
                            onPlaceAppInDock(app, slot)
                            appBeingAddedToDock = null
                        }
                    },
                    onCancelPlacement = { appBeingAddedToDock = null },
                    onOpenSettings = onOpenSettings
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset { oledPixelOffset }
                .padding(bottom = thumbZoneHeight)
        )
    }
}

@Composable
private fun LauncherHeader(
    homeUiState: HomeUiState,
    height: androidx.compose.ui.unit.Dp,
    collapsedFraction: Float,
    onRequestHomeRole: () -> Unit,
    onShowAlarms: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeatherApp: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = Color(0xFF101619)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 24.dp,
                    vertical = (14f - 9f * collapsedFraction).dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = homeUiState.timeText,
                    modifier = Modifier.clickable(onClick = onShowAlarms),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = (68f - 26f * collapsedFraction).sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = homeUiState.dateText,
                        modifier = Modifier.clickable(onClick = onOpenCalendar),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = (16f - 2f * collapsedFraction).sp
                    )
                    Row(
                        modifier = Modifier.clickable(onClick = onOpenWeatherApp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = homeUiState.weather.icon,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = (20f - 2f * collapsedFraction).sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.temperature_celsius,
                                homeUiState.weather.temperatureCelsius
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = (16f - 2f * collapsedFraction).sp
                        )
                    }
                }
            }
        }
        if (!homeUiState.isDefaultHome || collapsedFraction < 0.75f) {
            Spacer(modifier = Modifier.height(4.dp))
            when {
                !homeUiState.isHomeRoleAvailable -> Text(
                    text = stringResource(R.string.home_role_unavailable),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 12.sp
                )

                homeUiState.isDefaultHome -> Text(
                    text = stringResource(R.string.home_role_active),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 12.sp
                )

                else -> Button(
                    onClick = onRequestHomeRole,
                    modifier = Modifier.height(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.set_default_home),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .focusRequester(focusRequester),
        placeholder = {
            Text(
                text = stringResource(R.string.search_apps),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        },
        textStyle = TextStyle(
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 16.sp
        ),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = MaterialTheme.shapes.large,
        colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedContainerColor = Color(0xFF101619),
            unfocusedContainerColor = Color(0xFF101619),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

package com.ogtshadow.voidwisplauncher.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.AppsUiState
import com.ogtshadow.voidwisplauncher.apps.AppGroupOverride
import com.ogtshadow.voidwisplauncher.apps.aliasFromQuery
import com.ogtshadow.voidwisplauncher.apps.isOwnLauncherPackage
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.apps.LauncherAppsList
import com.ogtshadow.voidwisplauncher.apps.LauncherLetterIndex
import com.ogtshadow.voidwisplauncher.apps.SearchCategoryRail
import com.ogtshadow.voidwisplauncher.apps.SearchUiState
import com.ogtshadow.voidwisplauncher.dock.DockPager
import com.ogtshadow.voidwisplauncher.dock.DockUiState
import com.ogtshadow.voidwisplauncher.search.LauncherActionId
import com.ogtshadow.voidwisplauncher.search.PermissionSource
import com.ogtshadow.voidwisplauncher.search.SearchActionId
import com.ogtshadow.voidwisplauncher.search.SearchEngine
import com.ogtshadow.voidwisplauncher.search.SearchEngineSettings
import com.ogtshadow.voidwisplauncher.search.SearchMemory
import com.ogtshadow.voidwisplauncher.search.SearchMode
import com.ogtshadow.voidwisplauncher.search.SearchQuery
import com.ogtshadow.voidwisplauncher.search.SearchResult
import com.ogtshadow.voidwisplauncher.contacts.ContactActionId
import com.ogtshadow.voidwisplauncher.contacts.ContactPhone
import com.ogtshadow.voidwisplauncher.search.SearchResultPayload
import com.ogtshadow.voidwisplauncher.search.VISIBLE_HISTORY_SIZE
import com.ogtshadow.voidwisplauncher.search.appsOnly
import com.ogtshadow.voidwisplauncher.search.searchActionsFor
import com.ogtshadow.voidwisplauncher.search.searchListEntries
import com.ogtshadow.voidwisplauncher.search.searchSectionPositions
import com.ogtshadow.voidwisplauncher.search.shouldShowSectionHeaders
import com.ogtshadow.voidwisplauncher.settings.LauncherBackgroundPattern
import com.ogtshadow.voidwisplauncher.settings.LauncherSettingsScreen
import com.ogtshadow.voidwisplauncher.settings.LauncherSettingsUiState
import com.ogtshadow.voidwisplauncher.settings.SettingsPage
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherBackground
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherMotion
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography
import com.ogtshadow.voidwisplauncher.ui.theme.VoidWispTheme
import com.ogtshadow.voidwisplauncher.weather.WeatherError
import com.ogtshadow.voidwisplauncher.weather.WeatherIcon
import com.ogtshadow.voidwisplauncher.weather.widgetPrecipitation
import com.ogtshadow.voidwisplauncher.weather.WeatherLocation
import com.ogtshadow.voidwisplauncher.weather.WeatherResult
import com.ogtshadow.voidwisplauncher.weather.WeatherScreen
import com.ogtshadow.voidwisplauncher.weather.WeatherUiState
import java.time.Instant
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Co stoi w pasie po lewej stronie listy. */
private enum class IndexRail { LETTERS, CATEGORIES, NONE }

private val oledPixelOffsets = listOf(
    IntOffset.Zero,
    IntOffset(LauncherDimensions.oledPixelShift, 0),
    IntOffset(LauncherDimensions.oledPixelShift, LauncherDimensions.oledPixelShift),
    IntOffset(0, LauncherDimensions.oledPixelShift),
    IntOffset(-LauncherDimensions.oledPixelShift, LauncherDimensions.oledPixelShift),
    IntOffset(-LauncherDimensions.oledPixelShift, 0),
    IntOffset(-LauncherDimensions.oledPixelShift, -LauncherDimensions.oledPixelShift),
    IntOffset(0, -LauncherDimensions.oledPixelShift),
    IntOffset(LauncherDimensions.oledPixelShift, -LauncherDimensions.oledPixelShift)
)

@Composable
fun HomeScreen(
    ownPackageName: String,
    uiState: HomeUiState,
    appsUiState: AppsUiState,
    dockUiState: DockUiState,
    settingsUiState: LauncherSettingsUiState,
    weatherUiState: WeatherUiState,
    searchUiState: SearchUiState,
    onRequestHomeRole: () -> Unit,
    onLaunchApp: (LauncherApp) -> Unit,
    onShowAppDetails: (LauncherApp) -> Unit,
    onSetAppGroup: (LauncherApp, AppGroupOverride) -> Unit,
    onSetAppTags: (LauncherApp, List<String>) -> Unit,
    onPlaceAppInDock: (LauncherApp, Int) -> Unit,
    onRemoveAppFromDock: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    canPasteQuery: () -> Boolean,
    onPasteQuery: () -> Unit,
    onRunSearchAction: (SearchActionId) -> Unit,
    onSubmitSearch: (onLauncherAction: (LauncherActionId) -> Unit) -> Unit,
    onRunSearchResult: (
        payload: SearchResultPayload,
        onLauncherAction: (LauncherActionId) -> Unit
    ) -> Unit,
    loadContactPhones: suspend (contactId: Long) -> List<ContactPhone>,
    onContactAction: (SearchResultPayload.Contact, ContactActionId, String?) -> Unit,
    onShowAlarms: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeatherApp: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onSelectCurrentWeather: () -> Unit,
    onSelectWeatherFavorite: (WeatherLocation) -> Unit,
    onRemoveWeatherFavorite: (WeatherLocation) -> Unit,
    onSearchWeatherLocations: (String) -> Unit,
    onAddWeatherFavorite: (WeatherLocation) -> Unit,
    onRequestWeatherLocation: () -> Unit,
    onSetWeatherLocationNameEnabled: (Boolean) -> Unit,
    onSetAiApp: (LauncherApp?) -> Unit,
    onSetWeatherApp: (LauncherApp?) -> Unit,
    onSetCalendarApp: (LauncherApp?) -> Unit,
    onSetBackgroundPattern: (LauncherBackgroundPattern) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onToggleSource: (PermissionSource) -> Unit,
    onOpenSourceAppSettings: (PermissionSource) -> Unit,
    searchMemory: SearchMemory,
    onSetShortcutsEnabled: (Boolean) -> Unit,
    onSetSearchLearningEnabled: (Boolean) -> Unit,
    onSetSearchHistoryEnabled: (Boolean) -> Unit,
    onClearSearchMemory: () -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSaveSearchEngine: (engine: SearchEngine, replacedKey: String?) -> Unit,
    onRemoveSearchEngine: (SearchEngine) -> Unit,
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
                delay(LauncherMotion.oledPixelShiftIntervalMillis)
                oledPixelShiftIndex = (oledPixelShiftIndex + 1) % oledPixelOffsets.size
            }
        }
    }
    val oledPixelOffset = oledPixelOffsets[oledPixelShiftIndex]
    // Home zawsze wraca na ekran główny: nowy identyfikator zeruje otwarte ekrany w tej samej klatce.
    var settingsOpen by remember(uiState.homeIntentId) { mutableStateOf(false) }
    var settingsInitialPage by remember { mutableStateOf(SettingsPage.MAIN) }
    var weatherOpen by remember(uiState.homeIntentId) { mutableStateOf(false) }

    fun openSettings(page: SettingsPage) {
        settingsInitialPage = page
        settingsOpen = true
    }

    // Akcje launchera z paska (B6). Pogoda otwiera zawsze własny ekran launchera — wybrana
    // aplikacja pogody jest pod dotknięciem widżetu, a tu chodzi o funkcję samego launchera.
    val runLauncherAction: (LauncherActionId) -> Unit = { action ->
        onSearchQueryChange("")
        when (action) {
            LauncherActionId.SETTINGS -> openSettings(SettingsPage.MAIN)
            LauncherActionId.WEATHER -> weatherOpen = true
            LauncherActionId.WALLPAPER -> onOpenWallpaperPicker()
            LauncherActionId.HIDDEN_APPS -> openSettings(SettingsPage.APP_HIDDEN)
            LauncherActionId.APP_TAGS -> openSettings(SettingsPage.APP_TAGS)
            LauncherActionId.BACKGROUND_PATTERN -> openSettings(SettingsPage.APPEARANCE)
            LauncherActionId.DEFAULT_LAUNCHER -> openSettings(SettingsPage.HOME)
            LauncherActionId.SEARCH_SETTINGS -> openSettings(SettingsPage.SEARCH)
        }
    }

    VoidWispTheme {
        key(uiState.homeIntentId) {
            if (settingsOpen) {
                LauncherSettingsScreen(
                    settings = settingsUiState,
                    apps = appsUiState.apps,
                    hiddenApps = appsUiState.hiddenApps,
                    usageAccessGranted = appsUiState.usageAccessGranted,
                    isDefaultHome = uiState.isDefaultHome,
                    isHomeRoleAvailable = uiState.isHomeRoleAvailable,
                    onBack = { settingsOpen = false },
                    onRequestHomeRole = onRequestHomeRole,
                    onSetAiApp = onSetAiApp,
                    onSetWeatherApp = onSetWeatherApp,
                    onSetCalendarApp = onSetCalendarApp,
                    onSetBackgroundPattern = onSetBackgroundPattern,
                    onOpenUsageAccess = onOpenUsageAccess,
                    onToggleSource = onToggleSource,
                    onOpenSourceAppSettings = onOpenSourceAppSettings,
                    searchMemoryIsEmpty = searchMemory.isEmpty,
                    onSetShortcutsEnabled = onSetShortcutsEnabled,
                    onSetSearchLearningEnabled = onSetSearchLearningEnabled,
                    onSetSearchHistoryEnabled = onSetSearchHistoryEnabled,
                    onClearSearchMemory = onClearSearchMemory,
                    onSetSearchEngine = onSetSearchEngine,
                    onSaveSearchEngine = onSaveSearchEngine,
                    onRemoveSearchEngine = onRemoveSearchEngine,
                    onRestoreHiddenApp = { app -> onSetAppGroup(app, AppGroupOverride.AUTO) },
                    appTags = appsUiState.appTags,
                    onSetAppTags = onSetAppTags,
                    onDismissError = onDismissSettingsError,
                    initialPage = settingsInitialPage
                )
            } else if (weatherOpen) {
                WeatherScreen(
                    state = weatherUiState,
                    onBack = { weatherOpen = false },
                    onSelectCurrent = onSelectCurrentWeather,
                    onSelectFavorite = onSelectWeatherFavorite,
                    onRemoveFavorite = onRemoveWeatherFavorite,
                    onSearch = onSearchWeatherLocations,
                    onAddFavorite = onAddWeatherFavorite,
                    onRequestLocation = onRequestWeatherLocation,
                    onSetLocationNameEnabled = onSetWeatherLocationNameEnabled
                )
            } else {
                HomeContent(
                    ownPackageName = ownPackageName,
                    homeUiState = uiState,
                    appsUiState = appsUiState,
                    dockUiState = dockUiState,
                    searchUiState = searchUiState,
                    searchHistory = searchMemory.history,
                    searchEngines = settingsUiState.searchEngines,
                    contactsSearchActive =
                        PermissionSource.CONTACTS in settingsUiState.activeSources,
                    weather = weatherUiState.widget,
                    backgroundPattern = settingsUiState.backgroundPattern,
                    onLaunchApp = onLaunchApp,
                    onShowAppDetails = onShowAppDetails,
                    onSetAppGroup = onSetAppGroup,
                    onSetAppTags = onSetAppTags,
                    onPlaceAppInDock = onPlaceAppInDock,
                    onRemoveAppFromDock = onRemoveAppFromDock,
                    onSearchQueryChange = onSearchQueryChange,
                    canPasteQuery = canPasteQuery,
                    onPasteQuery = onPasteQuery,
                    onRunSearchAction = onRunSearchAction,
                    onRunSearchResult = { payload -> onRunSearchResult(payload, runLauncherAction) },
                    loadContactPhones = loadContactPhones,
                    onContactAction = onContactAction,
                    onSubmitSearch = { onSubmitSearch(runLauncherAction) },
                    onShowAlarms = onShowAlarms,
                    onOpenCalendar = onOpenCalendar,
                    onOpenWeatherApp = {
                        if (settingsUiState.weatherAppKey == null) {
                            weatherOpen = true
                        } else {
                            onOpenWeatherApp()
                        }
                    },
                    onOpenSettings = { openSettings(SettingsPage.MAIN) },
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
    ownPackageName: String,
    homeUiState: HomeUiState,
    appsUiState: AppsUiState,
    dockUiState: DockUiState,
    searchUiState: SearchUiState,
    searchHistory: List<String>,
    searchEngines: SearchEngineSettings,
    contactsSearchActive: Boolean,
    weather: WeatherResult,
    backgroundPattern: LauncherBackgroundPattern,
    onLaunchApp: (LauncherApp) -> Unit,
    onShowAppDetails: (LauncherApp) -> Unit,
    onSetAppGroup: (LauncherApp, AppGroupOverride) -> Unit,
    onSetAppTags: (LauncherApp, List<String>) -> Unit,
    onPlaceAppInDock: (LauncherApp, Int) -> Unit,
    onRemoveAppFromDock: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    canPasteQuery: () -> Boolean,
    onPasteQuery: () -> Unit,
    onRunSearchAction: (SearchActionId) -> Unit,
    onRunSearchResult: (SearchResultPayload) -> Unit,
    loadContactPhones: suspend (contactId: Long) -> List<ContactPhone>,
    onContactAction: (SearchResultPayload.Contact, ContactActionId, String?) -> Unit,
    onSubmitSearch: () -> Unit,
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
    // Wyniki pochodzą z przepływu w AppsViewModel, nie z kompozycji. Mogą być o klatkę do tyłu
    // za wpisanym tekstem, więc ekran sprawdza, czy policzono je dla aktualnego zapytania.
    val searchResultsAreFresh = searchUiState.query == appsUiState.searchQuery
    val searchApps = remember(searchUiState.results) { searchUiState.results.appsOnly() }
    val filteredApps = if (appsUiState.searchQuery.isBlank()) appsUiState.apps else searchApps
    // Jedna lista elementów dla wyników i dla paska kategorii — patrz searchListEntries.
    val computedSearchEntries = remember(searchUiState.results) {
        searchListEntries(
            results = searchUiState.results,
            showHeaders = shouldShowSectionHeaders(searchUiState.results, SearchResult::section)
        )
    }
    val searchEntries =
        if (appsUiState.searchQuery.isBlank()) emptyList() else computedSearchEntries
    val sectionPositions = remember(searchEntries) { searchSectionPositions(searchEntries) }
    // Akcje liczone tu, a nie w przepływie: funkcja jest czysta, więc pasek akcji pojawia się
    // razem z pierwszym znakiem, bez czekania na wyniki.
    val searchText = remember(appsUiState.searchQuery, searchEngines) {
        SearchQuery.of(appsUiState.searchQuery, searchEngines.engines).raw
    }
    val searchActions = remember(searchText, searchEngines) {
        searchActionsFor(searchText, webEngineName = searchEngines.defaultEngine.name)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    // Wstawki IME zmieniają się co klatkę animacji klawiatury. derivedStateOf sprawia, że ten
    // zakres rekomponuje się tylko przy przejściu widoczna/ukryta, a nie co piksel.
    val imeInsets = WindowInsets.ime
    val isKeyboardVisible by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    // Sprawdzany jest tylko typ zawartości schowka, przy otwarciu klawiatury na pustym polu.
    val canPaste = remember(isKeyboardVisible, appsUiState.searchQuery.isEmpty()) {
        isKeyboardVisible && appsUiState.searchQuery.isEmpty() && canPasteQuery()
    }
    val searchPullThresholdPx = with(density) {
        LauncherDimensions.searchPullThreshold.toPx()
    }
    var windowExpansionPx by remember { mutableFloatStateOf(0f) }
    var windowExpansionRangePx by remember { mutableFloatStateOf(0f) }
    var pullDownDistancePx by remember { mutableFloatStateOf(0f) }
    var searchGestureTriggered by remember { mutableStateOf(false) }
    var searchFocusRequest by remember { mutableIntStateOf(0) }
    var appBeingAddedToDock by remember { mutableStateOf<LauncherApp?>(null) }
    var remainingExpanded by remember { mutableStateOf(false) }
    // windowExpansionPx zmienia się przy każdej klatce przewijania; tu potrzebny jest tylko fakt
    // rozwinięcia, więc cały HomeContent nie rekomponuje się razem z gestem.
    val isWindowExpanded by remember { derivedStateOf { windowExpansionPx > 0f } }

    fun collapseAppWindow() {
        windowExpansionPx = 0f
        remainingExpanded = false
        focusManager.clearFocus()
        keyboardController?.hide()
        onSearchQueryChange("")
    }

    BackHandler(enabled = isWindowExpanded && !isKeyboardVisible) {
        collapseAppWindow()
    }

    LaunchedEffect(isKeyboardVisible) {
        if (!isKeyboardVisible) {
            windowExpansionPx = 0f
        }
    }

    // Złożony pasek jest zawsze pusty, niezależnie od tego, co go złożyło.
    val searchCollapse = remember { SearchCollapse() }
    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(isKeyboardVisible, isWindowFocused) {
        when (searchCollapse.update(isKeyboardVisible, isWindowFocused)) {
            SearchCollapseStep.KEEP -> return@LaunchedEffect
            SearchCollapseStep.CLEAR -> Unit
            // Powrót klawiatury zmienia klucz efektu i przerywa to czekanie.
            SearchCollapseStep.CLEAR_IF_STILL_HIDDEN -> delay(LauncherMotion.slowMillis.toLong())
        }
        searchCollapse.onCleared()
        collapseAppWindow()
    }

    LaunchedEffect(appsUiState.searchQuery) {
        listState.scrollToItem(0)
        if (appsUiState.searchQuery.isNotBlank()) {
            remainingExpanded = false
        }
    }

    val nestedScrollConnection = remember(listState, searchPullThresholdPx) {
        object : NestedScrollConnection {
            fun consumeScroll(deltaY: Float): Float {
                if (deltaY < 0f) {
                    pullDownDistancePx = 0f
                    searchGestureTriggered = false
                }
                val previous = windowExpansionPx.coerceIn(0f, windowExpansionRangePx)
                windowExpansionPx = appWindowExpansionAfterScroll(
                    expansion = previous,
                    range = windowExpansionRangePx,
                    scrollDelta = deltaY,
                    canScrollBackward = listState.canScrollBackward
                )
                return previous - windowExpansionPx
            }

            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                return Offset(
                    x = 0f,
                    y = consumeScroll(available.y)
                )
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val consumedY = consumeScroll(available.y)
                if (available.y > 0f && windowExpansionPx == 0f && !listState.canScrollBackward) {
                    pullDownDistancePx += available.y - consumedY
                    if (pullDownDistancePx >= searchPullThresholdPx && !searchGestureTriggered) {
                        searchGestureTriggered = true
                        searchFocusRequest++
                    }
                }
                return Offset(0f, consumedY)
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        val headerCenterHeight = maxHeight * LauncherDimensions.headerWindowCenterHeightFraction
        LauncherBackground(
            pattern = backgroundPattern,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .offset { oledPixelOffset }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val initialHeight = maxHeight * LauncherDimensions.appWindowInitialHeightFraction
                val expansionRange = maxHeight - initialHeight
                val expansionRangePx = with(density) { expansionRange.toPx() }
                LaunchedEffect(expansionRangePx) {
                    windowExpansionRangePx = expansionRangePx
                    windowExpansionPx = windowExpansionPx.coerceIn(0f, expansionRangePx)
                }
                val expansion = if (isKeyboardVisible) {
                    expansionRange
                } else {
                    with(density) { windowExpansionPx.coerceIn(0f, expansionRangePx).toDp() }
                }
                val scale = appWindowScale(
                    expansion = with(density) { expansion.toPx() },
                    range = expansionRangePx,
                    collapsedScale = LauncherDimensions.appWindowCollapsedScale
                )
                val windowHeight = initialHeight + expansion
                val bottomGap = windowHeight * (1f - scale) / 2
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(headerCenterHeight * 2),
                    contentAlignment = Alignment.Center
                ) {
                    LauncherHeader(
                        homeUiState = homeUiState,
                        weather = weather,
                        onShowAlarms = onShowAlarms,
                        onOpenCalendar = onOpenCalendar,
                        onOpenWeatherApp = onOpenWeatherApp
                    )
                }
                if (isWindowExpanded || isKeyboardVisible) {
                    val sideWidth =
                        maxWidth * (1f - LauncherDimensions.appWindowWidthFraction * scale) / 2
                    val collapseOnTap = Modifier.pointerInput(isKeyboardVisible) {
                        detectTapGestures { collapseAppWindow() }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(maxHeight - windowHeight * scale - bottomGap)
                            .then(collapseOnTap)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(bottomGap)
                            .then(collapseOnTap)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(sideWidth)
                            .then(collapseOnTap)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(sideWidth)
                            .then(collapseOnTap)
                    )
                }
                val windowShape = RoundedCornerShape(LauncherDimensions.dialogCornerRadius)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(LauncherDimensions.appWindowWidthFraction)
                        .height(windowHeight)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(windowShape)
                        .background(LauncherColors.panelBackground)
                        .border(
                            LauncherDimensions.dividerThickness,
                            LauncherColors.divider,
                            windowShape
                        )
                        .nestedScroll(nestedScrollConnection)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        LauncherAppsList(
                            apps = filteredApps,
                            frequentApps = appsUiState.frequentApps,
                            otherApps = appsUiState.otherApps,
                            searchQuery = appsUiState.searchQuery,
                            remainingExpanded = remainingExpanded,
                            onToggleRemaining = { remainingExpanded = !remainingExpanded },
                            isLoading = appsUiState.isLoading,
                            // Dopóki wyniki nie dogonią zapytania, nie twierdzimy, że ich nie ma.
                            emptyMessage = when {
                                appsUiState.searchQuery.isBlank() ->
                                    stringResource(R.string.no_launcher_apps)
                                !searchResultsAreFresh -> ""
                                searchUiState.mode == SearchMode.CONTACTS && !contactsSearchActive ->
                                    stringResource(R.string.search_contacts_disabled)
                                searchUiState.mode == SearchMode.ALL ->
                                    stringResource(R.string.no_matching_apps)
                                // Sam prefiks: jeszcze nie ma czego szukać.
                                searchText.isBlank() -> ""
                                else -> stringResource(R.string.no_matching_apps)
                            },
                            listState = listState,
                            onLaunchApp = { app ->
                                if (isOwnLauncherPackage(
                                        app.componentName.packageName,
                                        ownPackageName
                                    )
                                ) {
                                    onSearchQueryChange("")
                                    onOpenSettings()
                                    keyboardController?.hide()
                                } else {
                                    onLaunchApp(app)
                                }
                            },
                            onAddToDock = { app ->
                                appBeingAddedToDock = app
                                keyboardController?.hide()
                            },
                            onShowAppDetails = onShowAppDetails,
                            onSetAppGroup = onSetAppGroup,
                            appTags = appsUiState.appTags,
                            onSetAppTags = onSetAppTags,
                            // Uczenie paska w miejscu, w którym zawiódł (`U5`).
                            aliasCandidate = if (
                                searchResultsAreFresh && searchUiState.mode == SearchMode.ALL
                            ) {
                                aliasFromQuery(appsUiState.searchQuery)
                            } else {
                                null
                            },
                            aliasApps = appsUiState.apps,
                            searchEntries = searchEntries,
                            onRunResult = { payload ->
                                // Po wpisaniu prefiksu pisze się dalej.
                                if (payload !is SearchResultPayload.FillQuery) keyboardController?.hide()
                                onRunSearchResult(payload)
                            },
                            loadContactPhones = loadContactPhones,
                            onContactAction = { contact, action, number ->
                                keyboardController?.hide()
                                onContactAction(contact, action, number)
                            }
                        )

                        val indexRail = when {
                            appsUiState.searchQuery.isBlank() && filteredApps.isNotEmpty() ->
                                IndexRail.LETTERS
                            // Jedna sekcja nie ma czego indeksować — pas zostaje pusty.
                            sectionPositions.size >= 2 -> IndexRail.CATEGORIES
                            else -> IndexRail.NONE
                        }
                        // Zmiana paska wynika z wpisania lub skasowania tekstu, więc krótkie
                        // przenikanie jest reakcją na działanie użytkownika.
                        Crossfade(
                            targetState = indexRail,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight(),
                            animationSpec = tween(
                                durationMillis = LauncherMotion.fastMillis,
                                easing = FastOutSlowInEasing
                            ),
                            label = "indexRail"
                        ) { rail ->
                            when (rail) {
                                IndexRail.LETTERS -> LauncherLetterIndex(
                                    frequentApps = appsUiState.frequentApps,
                                    otherApps = appsUiState.otherApps,
                                    otherExpanded = remainingExpanded,
                                    listState = listState
                                )

                                IndexRail.CATEGORIES -> SearchCategoryRail(
                                    positions = sectionPositions,
                                    listState = listState
                                )

                                IndexRail.NONE -> Unit
                            }
                        }
                    }

                    SearchField(
                        query = appsUiState.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSubmit = {
                            val firstPayload = searchUiState.results.firstOrNull()?.payload
                            onSubmitSearch()
                            if (firstPayload !is SearchResultPayload.FillQuery) keyboardController?.hide()
                        },
                        focusRequester = focusRequester
                    )
                    if (
                        appsUiState.searchQuery.isEmpty() && isKeyboardVisible &&
                        (searchHistory.isNotEmpty() || canPaste)
                    ) {
                        SearchSuggestionsRow(
                            canPaste = canPaste,
                            onPaste = onPasteQuery,
                            history = searchHistory.take(VISIBLE_HISTORY_SIZE),
                            onSelect = onSearchQueryChange
                        )
                    }
                    if (searchActions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = LauncherSpacing.s),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            searchActions.forEach { action ->
                                key(action.id) {
                                    TextButton(
                                        onClick = {
                                            onRunSearchAction(action.id)
                                            keyboardController?.hide()
                                        },
                                        contentPadding = PaddingValues(
                                            horizontal = LauncherSpacing.xs
                                        )
                                    ) {
                                        Text(
                                            text = action.label ?: stringResource(action.labelResource),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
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
                .padding(bottom = LauncherDimensions.thumbZoneHeight)
        )
    }
}

@Composable
private fun LauncherHeader(
    homeUiState: HomeUiState,
    weather: WeatherResult,
    onShowAlarms: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeatherApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(LauncherDimensions.dialogCornerRadius)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth(LauncherDimensions.headerWindowWidthFraction)
            .clip(shape)
            .background(LauncherColors.panelBackground)
            .border(LauncherDimensions.dividerThickness, LauncherColors.divider, shape)
            .padding(LauncherSpacing.s)
    ) {
        val textMeasurer = rememberTextMeasurer()
        // Pomiar tylko przy zmianie godziny, nie przy każdej rekompozycji nagłówka.
        val measuredWidth = remember(textMeasurer, homeUiState.timeText) {
            textMeasurer.measure(
                text = homeUiState.timeText,
                style = LauncherTypography.clock,
                maxLines = 1
            ).size.width
        }
        val availableWidth = with(LocalDensity.current) { maxWidth.toPx() }
        val clockScale = if (measuredWidth > 0) {
            (availableWidth / measuredWidth).coerceAtMost(1f)
        } else {
            1f
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LauncherDimensions.minimumTouchTarget)
                    .clickable(onClick = onShowAlarms),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = homeUiState.timeText,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    style = LauncherTypography.clock.copy(
                        fontSize = LauncherTypography.clock.fontSize * clockScale,
                        lineHeight = LauncherTypography.clock.lineHeight * clockScale
                    )
                )
            }
            Spacer(modifier = Modifier.height(LauncherSpacing.xs))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .weight(LauncherDimensions.headerDateZoneFraction)
                        .fillMaxHeight()
                        .heightIn(min = LauncherDimensions.minimumTouchTarget)
                        .clickable(onClick = onOpenCalendar),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = homeUiState.dateText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        style = LauncherTypography.label
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f - LauncherDimensions.headerDateZoneFraction)
                        .fillMaxHeight()
                        .heightIn(min = LauncherDimensions.minimumTouchTarget)
                        .clickable(onClick = onOpenWeatherApp),
                    contentAlignment = Alignment.Center
                ) {
                    when (weather) {
                        WeatherResult.Loading -> Text(
                            stringResource(R.string.weather_loading),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            style = LauncherTypography.label
                        )
                        is WeatherResult.Error -> Text(
                            stringResource(
                                when (weather.reason) {
                                    WeatherError.NO_FAVORITES -> R.string.weather_not_found
                                    WeatherError.LOCATION_PERMISSION -> R.string.weather_missing_location_permission
                                    WeatherError.LOCATION_UNAVAILABLE -> R.string.weather_missing_location
                                    WeatherError.OFFLINE_NO_CACHE -> R.string.weather_missing_forecast
                                    WeatherError.SERVICE_UNAVAILABLE,
                                    WeatherError.STORAGE_ERROR -> R.string.weather_error_short
                                }
                            ),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            style = LauncherTypography.label
                        )
                        is WeatherResult.Available -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WeatherIcon(
                                    weather.forecast.weatherCode,
                                    weather.forecast.isDay,
                                    LauncherDimensions.weatherWidgetIconSize
                                )
                                // Bieżąca godzina prognozy zmienia się najwyżej co minutę — razem z
                                // tekstem zegara — więc tylko wtedy liczymy ją od nowa.
                                val precipitation = remember(weather.forecast, homeUiState.timeText) {
                                    weather.forecast.widgetPrecipitation(Instant.now())
                                }
                                Text(
                                    if (precipitation != null) {
                                        stringResource(
                                            R.string.weather_widget_temperature_and_precipitation,
                                            weather.forecast.temperatureCelsius.roundToInt(),
                                            precipitation
                                        )
                                    } else {
                                        stringResource(
                                            R.string.temperature_celsius,
                                            weather.forecast.temperatureCelsius.roundToInt()
                                        )
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = LauncherTypography.labelTabular
                                )
                            }
                            Spacer(modifier = Modifier.height(LauncherSpacing.xs))
                            // Brak lokalizacji to nie błąd odświeżenia: widget pokazuje wtedy
                            // zapisaną albo ulubioną, a powód jest na ekranie pogody.
                            val refreshFailed = weather.refreshError != null &&
                                weather.refreshError != WeatherError.LOCATION_PERMISSION &&
                                weather.refreshError != WeatherError.LOCATION_UNAVAILABLE
                            if (weather.cached) {
                                Text(
                                    stringResource(
                                        if (refreshFailed) R.string.weather_refresh_failed_short
                                        else R.string.weather_cached_short
                                    ),
                                    color = if (refreshFailed) {
                                        MaterialTheme.colorScheme.error
                                    } else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = LauncherTypography.label
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    // Tekst wstawiony spoza klawiatury (ostatnie wyszukiwanie, prefiks) ma kursor na końcu;
    // samo pole z `String` zostawiłoby go na początku.
    var fieldValue by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    val sync = remember { SearchFieldSync(query) }
    sync.replacementFor(query, fieldValue.text)?.let { text ->
        fieldValue = TextFieldValue(text, TextRange(text.length))
    }

    TextField(
        value = fieldValue,
        onValueChange = { changed ->
            val textChanged = changed.text != fieldValue.text
            fieldValue = changed
            if (textChanged) {
                sync.onTyped(changed.text)
                onQueryChange(changed.text)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LauncherSpacing.l, vertical = LauncherSpacing.s)
            .focusRequester(focusRequester),
        interactionSource = interactionSource,
        placeholder = {
            Text(
                text = stringResource(R.string.search_apps),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        textStyle = LauncherTypography.body.copy(color = MaterialTheme.colorScheme.onBackground),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        shape = MaterialTheme.shapes.small,
        colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedContainerColor = LauncherColors.transparent,
            unfocusedContainerColor = LauncherColors.transparent,
            focusedIndicatorColor = LauncherColors.transparent,
            unfocusedIndicatorColor = LauncherColors.transparent
        )
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LauncherSpacing.l)
            .height(
                if (isFocused) {
                    LauncherDimensions.searchUnderlineFocused
                } else {
                    LauncherDimensions.searchUnderline
                }
            )
            .background(
                if (isFocused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                }
            )
    )
}

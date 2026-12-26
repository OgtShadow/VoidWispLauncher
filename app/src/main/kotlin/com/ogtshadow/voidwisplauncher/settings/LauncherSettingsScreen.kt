package com.ogtshadow.voidwisplauncher.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.AppSelectionDialog
import com.ogtshadow.voidwisplauncher.apps.AppTagsDialog
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.search.PermissionDenial
import com.ogtshadow.voidwisplauncher.search.PermissionSource
import com.ogtshadow.voidwisplauncher.search.SearchActionsRepository
import com.ogtshadow.voidwisplauncher.search.SearchEngine
import com.ogtshadow.voidwisplauncher.search.SourceState
import com.ogtshadow.voidwisplauncher.search.SourceStatus
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherBackground
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography

@Composable
fun LauncherSettingsScreen(
    settings: LauncherSettingsUiState,
    apps: List<LauncherApp>,
    hiddenApps: List<LauncherApp>,
    appTags: Map<String, List<String>>,
    usageAccessGranted: Boolean,
    isDefaultHome: Boolean,
    isHomeRoleAvailable: Boolean,
    onBack: () -> Unit,
    onRequestHomeRole: () -> Unit,
    onSetAiApp: (LauncherApp?) -> Unit,
    onSetWeatherApp: (LauncherApp?) -> Unit,
    onSetCalendarApp: (LauncherApp?) -> Unit,
    onSetBackgroundPattern: (LauncherBackgroundPattern) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onToggleSource: (PermissionSource) -> Unit,
    onOpenSourceAppSettings: (PermissionSource) -> Unit,
    searchMemoryIsEmpty: Boolean,
    onSetShortcutsEnabled: (Boolean) -> Unit,
    onSetSearchLearningEnabled: (Boolean) -> Unit,
    onSetSearchHistoryEnabled: (Boolean) -> Unit,
    onClearSearchMemory: () -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSaveSearchEngine: (engine: SearchEngine, replacedKey: String?) -> Unit,
    onRemoveSearchEngine: (SearchEngine) -> Unit,
    onRestoreHiddenApp: (LauncherApp) -> Unit,
    onSetAppTags: (LauncherApp, List<String>) -> Unit,
    onDismissError: () -> Unit,
    initialPage: SettingsPage = SettingsPage.MAIN
) {
    var selectingAiApp by remember { mutableStateOf(false) }
    var selectingWeatherApp by remember { mutableStateOf(false) }
    var selectingCalendarApp by remember { mutableStateOf(false) }
    var editingTagsApp by remember { mutableStateOf<LauncherApp?>(null) }
    var addingSearchEngine by remember { mutableStateOf(false) }
    var editingSearchEngine by remember { mutableStateOf<SearchEngine?>(null) }
    var settingsPage by remember { mutableStateOf(initialPage) }
    val snackbarHostState = remember { SnackbarHostState() }
    val defaultAiApp = apps.firstOrNull {
        it.componentName.packageName == SearchActionsRepository.DEFAULT_AI_PACKAGE
    }
    val selectedAiApp = settings.aiAppKey?.let { selectedKey ->
        apps.firstOrNull { it.stableKey == selectedKey }
    } ?: if (settings.aiAppKey == null) {
        defaultAiApp
    } else {
        null
    }
    val selectedWeatherApp = settings.weatherAppKey?.let { selectedKey ->
        apps.firstOrNull { it.stableKey == selectedKey }
    }

    val selectedCalendarApp = settings.calendarAppKey?.let { selectedKey ->
        apps.firstOrNull { it.stableKey == selectedKey }
    }

    fun navigateBack() {
        val parent = settingsPage.parent()
        if (parent == null) onBack() else settingsPage = parent
    }

    BackHandler(onBack = ::navigateBack)
    LaunchedEffect(settings.errorMessage) {
        val message = settings.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissError()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LauncherBackground(
            pattern = settings.backgroundPattern,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LauncherDimensions.minimumTouchTarget)
                    .padding(horizontal = LauncherSpacing.l),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = ::navigateBack,
                    contentPadding = PaddingValues(horizontal = LauncherSpacing.s)
                ) {
                    Text(stringResource(R.string.settings_back))
                }
                Text(
                    text = stringResource(
                        when (settingsPage) {
                            SettingsPage.MAIN -> R.string.settings_title
                            SettingsPage.APPS -> R.string.settings_apps_heading
                            SettingsPage.APP_DEFAULTS -> R.string.settings_apps_defaults
                            SettingsPage.APP_TAGS -> R.string.settings_app_tags
                            SettingsPage.APP_HIDDEN -> R.string.settings_hidden_apps
                            SettingsPage.APP_USAGE -> R.string.settings_usage_access
                            SettingsPage.HOME -> R.string.settings_home_heading
                            SettingsPage.APPEARANCE -> R.string.settings_appearance_heading
                            SettingsPage.SEARCH -> R.string.settings_search_heading
                            SettingsPage.SEARCH_ENGINES -> R.string.settings_search_engines
                        }
                    ),
                    modifier = Modifier.padding(start = LauncherSpacing.s),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = LauncherTypography.title
                )
            }

            if (settings.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        horizontal = LauncherSpacing.l,
                        vertical = LauncherSpacing.xl
                    ),
                    verticalArrangement = Arrangement.spacedBy(LauncherSpacing.m)
                ) {
                    when (settingsPage) {
                        SettingsPage.MAIN -> {
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_apps_heading),
                                    summary = stringResource(R.string.settings_apps_summary),
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.APPS }
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_search_heading),
                                    summary = stringResource(R.string.settings_search_summary),
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.SEARCH }
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_home_heading),
                                    summary = stringResource(R.string.settings_home_summary),
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.HOME }
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_appearance_heading),
                                    summary = stringResource(R.string.settings_appearance_summary),
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.APPEARANCE }
                                )
                            }
                        }
                        SettingsPage.APPS -> {
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_apps_defaults),
                                    summary = stringResource(R.string.settings_apps_defaults_summary),
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.APP_DEFAULTS }
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_app_tags),
                                    summary = stringResource(R.string.settings_app_tags_summary),
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.APP_TAGS }
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_hidden_apps),
                                    summary = stringResource(R.string.settings_hidden_apps_summary),
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.APP_HIDDEN }
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_usage_access),
                                    summary = stringResource(R.string.settings_usage_access_summary),
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.APP_USAGE }
                                )
                            }
                        }
                        SettingsPage.APP_DEFAULTS -> {
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_ai_app),
                                    summary = selectedAiApp?.label
                                        ?: stringResource(
                                            if (settings.aiAppKey == null) R.string.settings_ai_fallback
                                            else R.string.settings_app_unavailable
                                        ),
                                    action = stringResource(R.string.settings_change),
                                    onClick = { selectingAiApp = true }
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_weather_app),
                                    summary = selectedWeatherApp?.label
                                        ?: stringResource(
                                            if (settings.weatherAppKey == null) R.string.weather_builtin
                                            else R.string.settings_app_unavailable
                                        ),
                                    action = stringResource(R.string.settings_change),
                                    onClick = { selectingWeatherApp = true }
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_calendar_app),
                                    summary = selectedCalendarApp?.label
                                        ?: stringResource(
                                            if (settings.calendarAppKey == null) R.string.settings_calendar_system
                                            else R.string.settings_app_unavailable
                                        ),
                                    action = stringResource(R.string.settings_change),
                                    onClick = { selectingCalendarApp = true }
                                )
                            }
                        }
                        SettingsPage.APP_TAGS -> {
                            items(apps, key = LauncherApp::stableKey) { app ->
                                val tags = appTags[app.stableKey].orEmpty()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = LauncherDimensions.minimumTouchTarget)
                                        .clickable { editingTagsApp = app },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.label, color = MaterialTheme.colorScheme.onSurface, style = LauncherTypography.body)
                                        Text(
                                            tags.joinToString(", ").ifBlank {
                                                stringResource(R.string.settings_app_tags_empty)
                                            },
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = LauncherTypography.label
                                        )
                                    }
                                    Text(
                                        stringResource(R.string.settings_change),
                                        color = LauncherColors.textSecondary,
                                        style = LauncherTypography.label
                                    )
                                }
                            }
                        }
                        SettingsPage.APP_HIDDEN -> {
                            if (hiddenApps.isEmpty()) {
                                item {
                                    Text(
                                        stringResource(R.string.settings_hidden_apps_empty),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = LauncherTypography.label
                                    )
                                }
                            } else {
                                items(hiddenApps, key = LauncherApp::stableKey) { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = LauncherDimensions.minimumTouchTarget),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            app.label,
                                            modifier = Modifier.weight(1f),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = LauncherTypography.body
                                        )
                                        TextButton(onClick = { onRestoreHiddenApp(app) }) {
                                            Text(stringResource(R.string.settings_restore_app))
                                        }
                                    }
                                }
                            }
                        }
                        SettingsPage.APP_USAGE -> {
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_usage_access),
                                    summary = stringResource(R.string.settings_usage_access_summary),
                                    action = stringResource(
                                        if (usageAccessGranted) R.string.settings_usage_access_granted
                                        else R.string.settings_usage_access_open
                                    ),
                                    onClick = onOpenUsageAccess
                                )
                            }
                        }
                        SettingsPage.HOME -> {
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_default_launcher),
                                    summary = stringResource(
                                        when {
                                            isDefaultHome -> R.string.home_role_active
                                            isHomeRoleAvailable -> R.string.settings_not_default_home
                                            else -> R.string.home_role_unavailable
                                        }
                                    ),
                                    action = stringResource(
                                        if (isDefaultHome) R.string.settings_default_action
                                        else R.string.set_default_home
                                    ),
                                    onClick = onRequestHomeRole,
                                    enabled = isHomeRoleAvailable && !isDefaultHome
                                )
                            }
                        }
                        SettingsPage.APPEARANCE -> {
                            items(LauncherBackgroundPattern.entries) { pattern ->
                                PatternChoice(
                                    pattern = pattern,
                                    selected = settings.backgroundPattern == pattern,
                                    onClick = { onSetBackgroundPattern(pattern) }
                                )
                            }
                        }
                        SettingsPage.SEARCH -> {
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_search_engines),
                                    summary = settings.searchEngines.defaultEngine.name,
                                    action = stringResource(R.string.settings_open),
                                    onClick = { settingsPage = SettingsPage.SEARCH_ENGINES }
                                )
                            }
                            items(PermissionSource.entries, key = PermissionSource::name) { source ->
                                PermissionSourceSetting(
                                    source = source,
                                    state = settings.source(source),
                                    onToggle = { onToggleSource(source) },
                                    onOpenAppSettings = { onOpenSourceAppSettings(source) }
                                )
                            }
                            item {
                                SettingsToggle(
                                    title = stringResource(R.string.settings_search_shortcuts),
                                    summary = stringResource(R.string.settings_search_shortcuts_summary),
                                    enabled = settings.shortcutsEnabled,
                                    onSetEnabled = onSetShortcutsEnabled
                                )
                            }
                            item {
                                SettingsToggle(
                                    title = stringResource(R.string.settings_search_learning),
                                    summary = stringResource(R.string.settings_search_learning_summary),
                                    enabled = settings.searchLearningEnabled,
                                    onSetEnabled = onSetSearchLearningEnabled
                                )
                            }
                            item {
                                SettingsToggle(
                                    title = stringResource(R.string.settings_search_history),
                                    summary = stringResource(R.string.settings_search_history_summary),
                                    enabled = settings.searchHistoryEnabled,
                                    onSetEnabled = onSetSearchHistoryEnabled
                                )
                            }
                            item {
                                SettingsChoice(
                                    title = stringResource(R.string.settings_search_memory_clear),
                                    summary = stringResource(R.string.settings_search_memory_clear_summary),
                                    action = stringResource(
                                        if (searchMemoryIsEmpty) R.string.settings_search_memory_empty
                                        else R.string.settings_clear
                                    ),
                                    onClick = onClearSearchMemory,
                                    enabled = !searchMemoryIsEmpty
                                )
                            }
                        }
                        SettingsPage.SEARCH_ENGINES -> {
                            items(settings.searchEngines.engines, key = SearchEngine::key) { engine ->
                                SearchEngineRow(
                                    engine = engine,
                                    isDefault = engine == settings.searchEngines.defaultEngine,
                                    onSelect = { onSetSearchEngine(engine) },
                                    onEdit = if (engine in settings.searchEngines.custom) {
                                        { editingSearchEngine = engine }
                                    } else {
                                        null
                                    }
                                )
                            }
                            item(key = "add-engine") {
                                TextButton(
                                    onClick = { addingSearchEngine = true },
                                    contentPadding = PaddingValues(horizontal = LauncherSpacing.s)
                                ) {
                                    Text(stringResource(R.string.settings_search_engine_add))
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = LauncherSpacing.l)
        )
    }

    if (addingSearchEngine || editingSearchEngine != null) {
        val edited = editingSearchEngine
        fun close() {
            addingSearchEngine = false
            editingSearchEngine = null
        }
        SearchEngineDialog(
            edited = edited,
            takenKeys = settings.searchEngines.engines.map(SearchEngine::key).toSet() -
                setOfNotNull(edited?.key),
            onSave = { engine ->
                onSaveSearchEngine(engine, edited?.key)
                close()
            },
            onRemove = {
                edited?.let(onRemoveSearchEngine)
                close()
            },
            onDismiss = ::close
        )
    }
    if (selectingAiApp) {
        AppSelectionDialog(
            title = stringResource(R.string.settings_ai_app),
            apps = apps,
            emptyMessage = stringResource(R.string.settings_no_apps),
            clearLabel = stringResource(R.string.settings_ai_fallback),
            onSelect = { app ->
                onSetAiApp(app)
                selectingAiApp = false
            },
            onClear = {
                onSetAiApp(null)
                selectingAiApp = false
            },
            onDismiss = { selectingAiApp = false }
        )
    }
    if (selectingWeatherApp) {
        AppSelectionDialog(
            title = stringResource(R.string.settings_weather_app),
            apps = apps,
            emptyMessage = stringResource(R.string.settings_no_apps),
            clearLabel = stringResource(R.string.weather_builtin),
            onSelect = { app ->
                onSetWeatherApp(app)
                selectingWeatherApp = false
            },
            onClear = {
                onSetWeatherApp(null)
                selectingWeatherApp = false
            },
            onDismiss = { selectingWeatherApp = false }
        )
    }
    if (selectingCalendarApp) {
        AppSelectionDialog(
            title = stringResource(R.string.settings_calendar_app),
            apps = apps,
            emptyMessage = stringResource(R.string.settings_no_apps),
            clearLabel = stringResource(R.string.settings_calendar_system),
            onSelect = { app ->
                onSetCalendarApp(app)
                selectingCalendarApp = false
            },
            onClear = {
                onSetCalendarApp(null)
                selectingCalendarApp = false
            },
            onDismiss = { selectingCalendarApp = false }
        )
    }
    editingTagsApp?.let { app ->
        AppTagsDialog(
            app = app,
            tags = appTags[app.stableKey].orEmpty(),
            onSave = { tags ->
                onSetAppTags(app, tags)
                editingTagsApp = null
            },
            onDismiss = { editingTagsApp = null }
        )
    }
}

@Composable
private fun SettingsChoice(
    title: String,
    summary: String,
    action: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LauncherDimensions.minimumTouchTarget)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = LauncherSpacing.s),
        horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                style = LauncherTypography.body
            )
            Text(
                text = summary,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = LauncherTypography.label
            )
        }
        Text(
            text = action,
            color = LauncherColors.textSecondary,
            style = LauncherTypography.label
        )
    }
}

/** Przełącznik źródła ze zgodą; przy jej braku zdanie z powodem i droga do ustawień Androida. */
@Composable
private fun PermissionSourceSetting(
    source: PermissionSource,
    state: SourceState,
    onToggle: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val texts = when (source) {
        PermissionSource.CONTACTS -> PermissionSourceTexts(
            title = R.string.settings_contacts_search,
            summary = R.string.settings_contacts_search_summary,
            denied = R.string.settings_contacts_denied
        )
        PermissionSource.CALENDAR -> PermissionSourceTexts(
            title = R.string.settings_calendar_search,
            summary = R.string.settings_calendar_search_summary,
            denied = R.string.settings_calendar_denied
        )
    }
    val withoutPermission = !state.permissionGranted
    Column(verticalArrangement = Arrangement.spacedBy(LauncherSpacing.m)) {
        SettingsChoice(
            title = stringResource(texts.title),
            summary = stringResource(texts.summary),
            action = stringResource(
                when (state.status) {
                    SourceStatus.ACTIVE -> R.string.settings_on
                    SourceStatus.OFF -> R.string.settings_off
                    SourceStatus.NEEDS_PERMISSION -> R.string.settings_no_permission
                }
            ),
            onClick = onToggle
        )
        if (withoutPermission && (state.enabled || state.denial != PermissionDenial.NONE)) {
            Text(
                stringResource(texts.denied),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = LauncherTypography.label
            )
        }
        if (withoutPermission &&
            (state.enabled || state.denial == PermissionDenial.PERMANENTLY_DENIED)
        ) {
            TextButton(
                onClick = onOpenAppSettings,
                contentPadding = PaddingValues(horizontal = LauncherSpacing.s)
            ) {
                Text(stringResource(R.string.settings_open_app_settings))
            }
        }
    }
}

private class PermissionSourceTexts(
    @param:StringRes val title: Int,
    @param:StringRes val summary: Int,
    @param:StringRes val denied: Int
)

@Composable
private fun SettingsToggle(
    title: String,
    summary: String,
    enabled: Boolean,
    onSetEnabled: (Boolean) -> Unit
) {
    SettingsChoice(
        title = title,
        summary = summary,
        action = stringResource(if (enabled) R.string.settings_on else R.string.settings_off),
        onClick = { onSetEnabled(!enabled) }
    )
}

@Composable
private fun PatternChoice(
    pattern: LauncherBackgroundPattern,
    selected: Boolean,
    onClick: () -> Unit
) {
    val labelResource = when (pattern) {
        LauncherBackgroundPattern.MINIMAL -> R.string.settings_pattern_minimal
        LauncherBackgroundPattern.GRID -> R.string.settings_pattern_grid
        LauncherBackgroundPattern.ORBITS -> R.string.settings_pattern_orbits
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LauncherDimensions.minimumTouchTarget)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = stringResource(labelResource),
            modifier = Modifier.padding(start = LauncherSpacing.s),
            color = MaterialTheme.colorScheme.onSurface,
            style = LauncherTypography.body
        )
    }
}

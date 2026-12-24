package com.ogtshadow.voidwisplauncher.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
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
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.search.SearchActionsRepository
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
    onSetBackgroundPattern: (LauncherBackgroundPattern) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onRestoreHiddenApp: (LauncherApp) -> Unit,
    onSetAppTags: (LauncherApp, List<String>) -> Unit,
    onDismissError: () -> Unit
) {
    var selectingAiApp by remember { mutableStateOf(false) }
    var selectingWeatherApp by remember { mutableStateOf(false) }
    var editingTagsApp by remember { mutableStateOf<LauncherApp?>(null) }
    var editingTagsText by remember { mutableStateOf("") }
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

    BackHandler(onBack = onBack)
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
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = LauncherSpacing.s)
                ) {
                    Text(stringResource(R.string.settings_back))
                }
                Text(
                    text = stringResource(R.string.settings_title),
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
                    item {
                        SettingsSectionTitle(stringResource(R.string.settings_apps_heading))
                    }
                    item {
                        SettingsChoice(
                            title = stringResource(R.string.settings_ai_app),
                            summary = selectedAiApp?.label
                                ?: stringResource(
                                    if (settings.aiAppKey == null) {
                                        R.string.settings_ai_fallback
                                    } else {
                                        R.string.settings_app_unavailable
                                    }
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
                                    if (settings.weatherAppKey == null) {
                                        R.string.weather_builtin
                                    } else {
                                        R.string.settings_app_unavailable
                                    }
                                ),
                            action = stringResource(R.string.settings_change),
                            onClick = { selectingWeatherApp = true }
                        )
                    }
                    item {
                        SettingsChoice(
                            title = stringResource(R.string.settings_usage_access),
                            summary = stringResource(R.string.settings_usage_access_summary),
                            action = stringResource(
                                if (usageAccessGranted) {
                                    R.string.settings_usage_access_granted
                                } else {
                                    R.string.settings_usage_access_open
                                }
                            ),
                            onClick = onOpenUsageAccess
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(LauncherSpacing.xl))
                        SettingsSectionTitle(stringResource(R.string.settings_app_tags))
                    }
                    items(apps, key = LauncherApp::stableKey) { app ->
                        val tags = appTags[app.stableKey].orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = LauncherDimensions.minimumTouchTarget)
                                .clickable {
                                    editingTagsApp = app
                                    editingTagsText = tags.joinToString(", ")
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = LauncherTypography.body
                                )
                                Text(
                                    text = tags.joinToString(", ").ifBlank {
                                        stringResource(R.string.settings_app_tags_empty)
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = LauncherTypography.label
                                )
                            }
                            Text(
                                text = stringResource(R.string.settings_change),
                                color = LauncherColors.textSecondary,
                                style = LauncherTypography.label
                            )
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(LauncherSpacing.xl))
                        SettingsSectionTitle(stringResource(R.string.settings_hidden_apps))
                    }
                    if (hiddenApps.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.settings_hidden_apps_empty),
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
                                    text = app.label,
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
                    item {
                        Spacer(modifier = Modifier.height(LauncherSpacing.xl))
                        SettingsSectionTitle(stringResource(R.string.settings_home_heading))
                    }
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
                                if (isDefaultHome) {
                                    R.string.settings_default_action
                                } else {
                                    R.string.set_default_home
                                }
                            ),
                            onClick = onRequestHomeRole,
                            enabled = isHomeRoleAvailable && !isDefaultHome
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(LauncherSpacing.xl))
                        SettingsSectionTitle(stringResource(R.string.settings_appearance_heading))
                    }
                    items(LauncherBackgroundPattern.entries) { pattern ->
                        PatternChoice(
                            pattern = pattern,
                            selected = settings.backgroundPattern == pattern,
                            onClick = { onSetBackgroundPattern(pattern) }
                        )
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
    editingTagsApp?.let { app ->
        AlertDialog(
            onDismissRequest = { editingTagsApp = null },
            title = { Text(app.label) },
            text = {
                TextField(
                    value = editingTagsText,
                    onValueChange = { editingTagsText = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.app_tags_input)) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetAppTags(
                        app,
                        editingTagsText.split(',').map(String::trim).filter(String::isNotBlank)
                    )
                    editingTagsApp = null
                }) {
                    Text(stringResource(R.string.app_tags_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTagsApp = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onBackground,
        style = LauncherTypography.title
    )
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

@Composable
private fun AppSelectionDialog(
    title: String,
    apps: List<LauncherApp>,
    emptyMessage: String,
    clearLabel: String,
    onSelect: (LauncherApp) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (apps.isEmpty()) {
                Text(emptyMessage)
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(
                        max = LauncherDimensions.appSelectionDialogMaxHeight
                    )
                ) {
                    item(key = "clear-selection") {
                        TextButton(
                            onClick = onClear,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = clearLabel,
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    items(apps, key = LauncherApp::stableKey) { app ->
                        TextButton(
                            onClick = { onSelect(app) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = app.label,
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

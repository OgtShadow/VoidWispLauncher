package com.ogtshadow.voidwisplauncher.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.search.LauncherActionId
import com.ogtshadow.voidwisplauncher.search.SearchResult
import com.ogtshadow.voidwisplauncher.search.SearchResultPayload

@Composable
fun LauncherAppsList(
    apps: List<LauncherApp>,
    frequentApps: List<LauncherApp>,
    otherApps: List<LauncherApp>,
    searchQuery: String,
    remainingExpanded: Boolean,
    onToggleRemaining: () -> Unit,
    isLoading: Boolean,
    emptyMessage: String,
    listState: LazyListState,
    onLaunchApp: (LauncherApp) -> Unit,
    onAddToDock: (LauncherApp) -> Unit,
    onShowAppDetails: (LauncherApp) -> Unit,
    onSetAppGroup: (LauncherApp, AppGroupOverride) -> Unit,
    appTags: Map<String, List<String>>,
    onSetAppTags: (LauncherApp, List<String>) -> Unit,
    launcherActions: List<SearchResult> = emptyList(),
    showSectionHeaders: Boolean = false,
    onRunLauncherAction: (LauncherActionId) -> Unit = {}
) {
    var editingTagsApp by remember { mutableStateOf<LauncherApp?>(null) }
    var editingTagsText by remember { mutableStateOf("") }
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            apps.isEmpty() && isLoading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.secondary
            )

            apps.isEmpty() && launcherActions.isEmpty() -> Text(
                text = emptyMessage,
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.onBackground,
                style = LauncherTypography.body
            )

            else -> LazyColumn(
                state = listState,
                reverseLayout = searchQuery.isNotBlank(),
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(
                        start = LauncherDimensions.letterRailWidth + LauncherSpacing.l,
                        end = LauncherSpacing.l
                    ),
                contentPadding = PaddingValues(vertical = LauncherSpacing.s),
            ) {
                if (searchQuery.isBlank()) {
                    items(frequentApps, key = LauncherApp::stableKey) { app ->
                        LauncherAppRow(
                            app,
                            onLaunchApp,
                            onAddToDock,
                            onShowAppDetails,
                            onSetAppGroup,
                            onEditTags = { selected ->
                                editingTagsApp = selected
                                editingTagsText = appTags[selected.stableKey].orEmpty().joinToString(", ")
                            }
                        )
                    }
                    if (otherApps.isNotEmpty()) {
                        item(key = "remaining-header") {
                            Text(
                                text = stringResource(R.string.app_group_remaining, otherApps.size),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = LauncherDimensions.minimumTouchTarget)
                                    .clickable(onClick = onToggleRemaining)
                                    .padding(horizontal = LauncherSpacing.s),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = LauncherTypography.label
                            )
                        }
                        if (remainingExpanded) {
                            items(otherApps, key = LauncherApp::stableKey) { app ->
                                LauncherAppRow(
                                    app,
                                    onLaunchApp,
                                    onAddToDock,
                                    onShowAppDetails,
                                    onSetAppGroup,
                                    onEditTags = { selected ->
                                        editingTagsApp = selected
                                        editingTagsText = appTags[selected.stableKey].orEmpty().joinToString(", ")
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // Lista wyników jest odwrócona (pierwszy wynik przy polu wyszukiwania), więc
                    // nagłówek sekcji idzie za jej wierszami, żeby na ekranie stał nad nimi.
                    items(apps, key = LauncherApp::stableKey) { app ->
                        LauncherAppRow(
                            app,
                            onLaunchApp,
                            onAddToDock,
                            onShowAppDetails,
                            onSetAppGroup,
                            onEditTags = { selected ->
                                editingTagsApp = selected
                                editingTagsText = appTags[selected.stableKey].orEmpty().joinToString(", ")
                            }
                        )
                    }
                    if (showSectionHeaders && apps.isNotEmpty()) {
                        item(key = "section-apps") {
                            SearchSectionHeader(stringResource(R.string.search_section_apps))
                        }
                    }
                    items(launcherActions, key = SearchResult::id) { result ->
                        val actionId = (result.payload as? SearchResultPayload.LauncherAction)?.id
                        if (actionId != null) {
                            LauncherActionRow(
                                title = result.title,
                                onClick = { onRunLauncherAction(actionId) }
                            )
                        }
                    }
                    if (showSectionHeaders && launcherActions.isNotEmpty()) {
                        item(key = "section-launcher") {
                            SearchSectionHeader(stringResource(R.string.search_section_launcher))
                        }
                    }
                }
            }
        }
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
private fun SearchSectionHeader(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LauncherSpacing.s, vertical = LauncherSpacing.xs),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = LauncherTypography.label
    )
}

/** Wiersz akcji launchera: wygląda jak wiersz aplikacji (zwarta wysokość listy), ale bez menu. */
@Composable
private fun LauncherActionRow(title: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Text(
        text = title,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LauncherDimensions.appListCompactRowMinHeight)
            .background(if (isPressed) LauncherColors.surface else LauncherColors.transparent)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(horizontal = LauncherSpacing.s),
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = LauncherTypography.appName
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherAppRow(
    app: LauncherApp,
    onLaunchApp: (LauncherApp) -> Unit,
    onAddToDock: (LauncherApp) -> Unit,
    onShowAppDetails: (LauncherApp) -> Unit,
    onSetAppGroup: (LauncherApp, AppGroupOverride) -> Unit,
    onEditTags: (LauncherApp) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = app.label,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LauncherDimensions.appListCompactRowMinHeight)
                .background(
                    if (isPressed) LauncherColors.surface else LauncherColors.transparent
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { onLaunchApp(app) },
                    onLongClick = { menuExpanded = true }
                )
                .padding(horizontal = LauncherSpacing.s),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = LauncherTypography.appName
        )

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.dock_add_app)) },
                onClick = {
                    menuExpanded = false
                    onAddToDock(app)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_info)) },
                onClick = {
                    menuExpanded = false
                    onShowAppDetails(app)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_edit_tags)) },
                onClick = {
                    menuExpanded = false
                    onEditTags(app)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_always_frequent)) },
                onClick = {
                    menuExpanded = false
                    onSetAppGroup(app, AppGroupOverride.FREQUENT)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_move_to_remaining)) },
                onClick = {
                    menuExpanded = false
                    onSetAppGroup(app, AppGroupOverride.OTHER)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_hide)) },
                onClick = {
                    menuExpanded = false
                    onSetAppGroup(app, AppGroupOverride.HIDDEN)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_assign_automatically)) },
                onClick = {
                    menuExpanded = false
                    onSetAppGroup(app, AppGroupOverride.AUTO)
                }
            )
        }
    }
}

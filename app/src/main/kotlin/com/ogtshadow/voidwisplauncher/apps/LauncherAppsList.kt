package com.ogtshadow.voidwisplauncher.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.contacts.ContactActionId
import com.ogtshadow.voidwisplauncher.contacts.ContactNumberStep
import com.ogtshadow.voidwisplauncher.contacts.ContactPhone
import com.ogtshadow.voidwisplauncher.contacts.contactActionsFor
import com.ogtshadow.voidwisplauncher.contacts.contactNumberStep
import com.ogtshadow.voidwisplauncher.contacts.orderedContactPhones
import com.ogtshadow.voidwisplauncher.search.SearchListEntry
import com.ogtshadow.voidwisplauncher.search.SearchResultPayload
import com.ogtshadow.voidwisplauncher.search.labelResource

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
    aliasCandidate: String? = null,
    aliasApps: List<LauncherApp> = emptyList(),
    searchEntries: List<SearchListEntry> = emptyList(),
    onRunResult: (SearchResultPayload) -> Unit = {},
    loadContactPhones: suspend (contactId: Long) -> List<ContactPhone> = { emptyList() },
    onContactAction: (SearchResultPayload.Contact, ContactActionId, String?) -> Unit = { _, _, _ -> }
) {
    var editingTagsApp by remember { mutableStateOf<LauncherApp?>(null) }
    var editingTagsText by remember { mutableStateOf("") }
    var addingAlias by remember { mutableStateOf<String?>(null) }
    val isSearching = searchQuery.isNotBlank()
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            apps.isEmpty() && isLoading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.secondary
            )

            (if (isSearching) searchEntries.isEmpty() else apps.isEmpty()) -> Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = LauncherSpacing.l),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = emptyMessage,
                    color = MaterialTheme.colorScheme.onBackground,
                    style = LauncherTypography.body
                )
                if (aliasCandidate != null && aliasApps.isNotEmpty()) {
                    TextButton(onClick = { addingAlias = aliasCandidate }) {
                        Text(
                            stringResource(R.string.app_add_alias, aliasCandidate),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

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
                    // Kolejność i nagłówki wyznacza searchListEntries — z tej samej listy pasek
                    // kategorii liczy pozycje sekcji.
                    items(
                        searchEntries,
                        key = SearchListEntry::key,
                        contentType = { entry ->
                            when (entry) {
                                is SearchListEntry.Header -> "header"
                                is SearchListEntry.Result -> entry.result.section
                            }
                        }
                    ) { entry ->
                        when (entry) {
                            is SearchListEntry.Header ->
                                SearchSectionHeader(stringResource(entry.section.labelResource))

                            is SearchListEntry.Result -> when (val payload = entry.result.payload) {
                                is SearchResultPayload.App -> LauncherAppRow(
                                    payload.app,
                                    onLaunchApp,
                                    onAddToDock,
                                    onShowAppDetails,
                                    onSetAppGroup,
                                    onEditTags = { selected ->
                                        editingTagsApp = selected
                                        editingTagsText = appTags[selected.stableKey].orEmpty().joinToString(", ")
                                    }
                                )

                                is SearchResultPayload.Contact -> ContactResultRow(
                                    title = entry.result.title,
                                    contact = payload,
                                    onOpen = { onRunResult(payload) },
                                    loadPhones = loadContactPhones,
                                    onContactAction = onContactAction
                                )

                                is SearchResultPayload.Answer,
                                is SearchResultPayload.LauncherAction,
                                is SearchResultPayload.DialNumber,
                                is SearchResultPayload.WebSearch,
                                is SearchResultPayload.AskAi,
                                is SearchResultPayload.FillQuery,
                                is SearchResultPayload.CalendarDay,
                                is SearchResultPayload.CalendarEvent,
                                is SearchResultPayload.AddContact -> SearchResultRow(
                                    title = entry.result.title,
                                    subtitle = entry.result.subtitle,
                                    onClick = { onRunResult(payload) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    addingAlias?.let { alias ->
        AppSelectionDialog(
            title = stringResource(R.string.app_alias_choose, alias),
            apps = aliasApps,
            emptyMessage = stringResource(R.string.no_launcher_apps),
            onSelect = { app ->
                onSetAppTags(app, appTags[app.stableKey].orEmpty() + alias)
                addingAlias = null
            },
            onDismiss = { addingAlias = null }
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

/**
 * Wiersz wyniku bez menu przytrzymania (akcja launchera, „Zadzwoń pod…", „Dodaj kontakt"):
 * wygląda jak wiersz aplikacji (zwarta wysokość listy). [subtitle] to opcjonalna druga linia.
 */
@Composable
private fun SearchResultRow(title: String, subtitle: String?, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LauncherDimensions.appListCompactRowMinHeight)
            .background(if (isPressed) LauncherColors.surface else LauncherColors.transparent)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = LauncherSpacing.s),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = LauncherTypography.appName
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = LauncherTypography.label
            )
        }
    }
}

/**
 * Wiersz kontaktu (`K4`, `K5`): dotknięcie otwiera kartę, przytrzymanie — menu Zadzwoń / SMS /
 * Otwórz kontakt. Numery czytane dopiero przy otwarciu menu; przy kilku numerach to samo menu
 * zamienia się w listę numerów (`D6`).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactResultRow(
    title: String,
    contact: SearchResultPayload.Contact,
    onOpen: () -> Unit,
    loadPhones: suspend (contactId: Long) -> List<ContactPhone>,
    onContactAction: (SearchResultPayload.Contact, ContactActionId, String?) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var phones by remember { mutableStateOf(emptyList<ContactPhone>()) }
    var choosingNumberFor by remember { mutableStateOf<ContactActionId?>(null) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(menuExpanded) {
        if (menuExpanded && contact.hasPhoneNumber) phones = loadPhones(contact.id)
    }

    fun closeMenu() {
        menuExpanded = false
        choosingNumberFor = null
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LauncherDimensions.appListCompactRowMinHeight)
                .background(if (isPressed) LauncherColors.surface else LauncherColors.transparent)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onOpen,
                    onLongClick = {
                        choosingNumberFor = null
                        menuExpanded = true
                    }
                )
                .wrapContentHeight(Alignment.CenterVertically)
                .padding(horizontal = LauncherSpacing.s),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = LauncherTypography.appName
        )

        DropdownMenu(expanded = menuExpanded, onDismissRequest = ::closeMenu) {
            val choosingFor = choosingNumberFor
            if (choosingFor == null) {
                contactActionsFor(contact.hasPhoneNumber).forEach { action ->
                    DropdownMenuItem(
                        text = { Text(stringResource(action.labelResource)) },
                        onClick = {
                            val step = if (action == ContactActionId.OPEN) {
                                ContactNumberStep.None
                            } else {
                                contactNumberStep(phones)
                            }
                            when (step) {
                                is ContactNumberStep.Choose -> choosingNumberFor = action
                                is ContactNumberStep.Direct -> {
                                    closeMenu()
                                    onContactAction(contact, action, step.phone.number)
                                }
                                // Bez numeru (albo jeszcze niewczytanego) zostaje karta kontaktu.
                                ContactNumberStep.None -> {
                                    closeMenu()
                                    onContactAction(contact, ContactActionId.OPEN, null)
                                }
                            }
                        }
                    )
                }
            } else {
                orderedContactPhones(phones).forEach { phone ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                phone.typeLabel?.let { type ->
                                    stringResource(R.string.contact_phone_with_type, type, phone.number)
                                } ?: phone.number
                            )
                        },
                        onClick = {
                            closeMenu()
                            onContactAction(contact, choosingFor, phone.number)
                        }
                    )
                }
            }
        }
    }
}

private val ContactActionId.labelResource: Int
    get() = when (this) {
        ContactActionId.CALL -> R.string.contact_call
        ContactActionId.MESSAGE -> R.string.contact_message
        ContactActionId.OPEN -> R.string.contact_open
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

package com.ogtshadow.voidwisplauncher.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.AppsUiState
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.apps.LauncherAppsList
import com.ogtshadow.voidwisplauncher.apps.LauncherLetterIndex
import com.ogtshadow.voidwisplauncher.apps.normalizeAppSearchText
import com.ogtshadow.voidwisplauncher.ui.theme.VoidWispTheme

private val expandedHeaderHeight = 176.dp
private val collapsedHeaderHeight = 84.dp
private val thumbZoneHeight = 112.dp
private val searchPullThreshold = 72.dp

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    appsUiState: AppsUiState,
    onRequestHomeRole: () -> Unit,
    onLaunchApp: (LauncherApp) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchWithGemini: () -> Unit,
    onSearchGoogle: () -> Unit,
    onSearchPlayStore: () -> Unit,
    onShareSearchQuery: () -> Unit,
    onDismissError: () -> Unit
) {
    VoidWispTheme {
        key(uiState.homeIntentId) {
            HomeContent(
                homeUiState = uiState,
                appsUiState = appsUiState,
                onRequestHomeRole = onRequestHomeRole,
                onLaunchApp = onLaunchApp,
                onSearchQueryChange = onSearchQueryChange,
                onSearchWithGemini = onSearchWithGemini,
                onSearchGoogle = onSearchGoogle,
                onSearchPlayStore = onSearchPlayStore,
                onShareSearchQuery = onShareSearchQuery,
                onDismissError = onDismissError
            )
        }
    }
}

@Composable
private fun HomeContent(
    homeUiState: HomeUiState,
    appsUiState: AppsUiState,
    onRequestHomeRole: () -> Unit,
    onLaunchApp: (LauncherApp) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchWithGemini: () -> Unit,
    onSearchGoogle: () -> Unit,
    onSearchPlayStore: () -> Unit,
    onShareSearchQuery: () -> Unit,
    onDismissError: () -> Unit
) {
    val listState = rememberLazyListState()
    val normalizedQuery = remember(appsUiState.searchQuery) {
        normalizeAppSearchText(appsUiState.searchQuery.trim())
    }
    val filteredApps = remember(appsUiState.apps, appsUiState.searchQuery) {
        if (normalizedQuery.isEmpty()) {
            appsUiState.apps
        } else {
            appsUiState.apps.filter { app ->
                normalizeAppSearchText(app.label).contains(normalizedQuery)
            }
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val collapseRangePx = with(density) {
        (expandedHeaderHeight - collapsedHeaderHeight).toPx()
    }
    val searchPullThresholdPx = with(density) { searchPullThreshold.toPx() }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }
    var pullDownDistancePx by remember { mutableFloatStateOf(0f) }
    var searchGestureTriggered by remember { mutableStateOf(false) }
    var searchFocusRequest by remember { mutableIntStateOf(0) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
        ) {
            LauncherHeader(
                homeUiState = homeUiState,
                height = headerHeight,
                collapsedFraction = collapsedFraction,
                onRequestHomeRole = onRequestHomeRole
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
                        }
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
                            onSearchWithGemini()
                            keyboardController?.hide()
                        }) {
                            Text(stringResource(R.string.search_with_gemini))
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

            Spacer(modifier = Modifier.height(thumbZoneHeight))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = thumbZoneHeight)
        )
    }
}

@Composable
private fun LauncherHeader(
    homeUiState: HomeUiState,
    height: androidx.compose.ui.unit.Dp,
    collapsedFraction: Float,
    onRequestHomeRole: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.app_name),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = (28f - 8f * collapsedFraction).sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 4.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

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

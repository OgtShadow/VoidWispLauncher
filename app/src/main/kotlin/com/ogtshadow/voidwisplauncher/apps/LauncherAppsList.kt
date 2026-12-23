package com.ogtshadow.voidwisplauncher.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.remember
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography
import com.ogtshadow.voidwisplauncher.R

@Composable
fun LauncherAppsList(
    apps: List<LauncherApp>,
    isLoading: Boolean,
    emptyMessage: String,
    listState: LazyListState,
    onLaunchApp: (LauncherApp) -> Unit,
    onAddToDock: (LauncherApp) -> Unit,
    onShowAppDetails: (LauncherApp) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            apps.isEmpty() && isLoading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.secondary
            )

            apps.isEmpty() -> Text(
                text = emptyMessage,
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.onBackground,
                style = LauncherTypography.body
            )

            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = LauncherDimensions.letterRailWidth + LauncherSpacing.l,
                        end = LauncherSpacing.l
                    ),
                contentPadding = PaddingValues(vertical = LauncherSpacing.s),
                verticalArrangement = Arrangement.spacedBy(LauncherSpacing.s)
            ) {
                items(
                    items = apps,
                    key = { app -> app.stableKey }
                ) { app ->
                    LauncherAppRow(
                        app = app,
                        onLaunchApp = onLaunchApp,
                        onAddToDock = onAddToDock,
                        onShowAppDetails = onShowAppDetails
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherAppRow(
    app: LauncherApp,
    onLaunchApp: (LauncherApp) -> Unit,
    onAddToDock: (LauncherApp) -> Unit,
    onShowAppDetails: (LauncherApp) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = app.label,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LauncherDimensions.appRowMinHeight)
                .background(
                    if (isPressed) LauncherColors.surface else LauncherColors.background
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { onLaunchApp(app) },
                    onLongClick = { menuExpanded = true }
                )
                .padding(horizontal = LauncherSpacing.s, vertical = LauncherSpacing.m),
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
        }
    }
}

package com.ogtshadow.voidwisplauncher.dock

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Image
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.LauncherApp

@Composable
fun DockPager(
    slots: List<LauncherApp?>,
    icons: Map<String, android.graphics.Bitmap>,
    placingApp: LauncherApp?,
    onLaunchApp: (LauncherApp) -> Unit,
    onRemoveApp: (Int) -> Unit,
    onMoveApp: (LauncherApp, Int) -> Unit,
    onSelectPlacement: (Int) -> Unit,
    onCancelPlacement: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { DOCK_PAGE_COUNT })
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (placingApp == null) 112.dp else 148.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        placingApp?.let { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dock_placement_prompt, app.label),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(
                    onClick = onCancelPlacement,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(DOCK_SLOTS_PER_PAGE) { localIndex ->
                    val slotIndex = page * DOCK_SLOTS_PER_PAGE + localIndex
                    DockSlot(
                        app = slots.getOrNull(slotIndex),
                        icon = slots.getOrNull(slotIndex)?.let { icons[it.stableKey] },
                        slotIndex = slotIndex,
                        slots = slots,
                        placingApp = placingApp,
                        onLaunchApp = onLaunchApp,
                        onRemoveApp = onRemoveApp,
                        onMoveApp = onMoveApp,
                        onSelectPlacement = onSelectPlacement,
                        onOpenSettings = onOpenSettings
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .then(
                    if (placingApp == null) {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = onOpenSettings
                        )
                    } else {
                        Modifier
                    }
                ),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(DOCK_PAGE_COUNT) { page ->
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            color = if (pagerState.currentPage == page) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                            },
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockSlot(
    app: LauncherApp?,
    icon: android.graphics.Bitmap?,
    slotIndex: Int,
    slots: List<LauncherApp?>,
    placingApp: LauncherApp?,
    onLaunchApp: (LauncherApp) -> Unit,
    onRemoveApp: (Int) -> Unit,
    onMoveApp: (LauncherApp, Int) -> Unit,
    onSelectPlacement: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showSlotPicker by remember { mutableStateOf(false) }
    val placementDescription = when {
        placingApp == null -> null
        app == null -> stringResource(R.string.dock_add_to_slot, slotIndex + 1)
        else -> stringResource(
            R.string.dock_replace_slot,
            app.label,
            placingApp.label
        )
    }

    Box(
        modifier = Modifier
            .size(64.dp)
            .then(
                when {
                    placingApp != null -> Modifier
                        .clickable { onSelectPlacement(slotIndex) }
                        .semantics {
                            placementDescription?.let { contentDescription = it }
                        }

                    app == null -> Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = onOpenSettings
                    )
                    else -> Modifier.combinedClickable(
                        onClick = { onLaunchApp(app) },
                        onLongClick = { menuExpanded = true }
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                bitmap = remember(icon) { icon.asImageBitmap() },
                contentDescription = app?.label,
                modifier = Modifier
                    .size(48.dp)
                    .padding(2.dp)
            )
        } else if (app != null) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        } else if (placingApp != null) {
            Text(
                text = "+",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 36.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Light
            )
        }

        if (app != null && placingApp == null) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.dock_remove_app)) },
                    onClick = {
                        menuExpanded = false
                        onRemoveApp(slotIndex)
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.dock_change_slot)) },
                    onClick = {
                        menuExpanded = false
                        showSlotPicker = true
                    }
                )
            }
            if (showSlotPicker) {
                DockSlotPickerDialog(
                    app = app,
                    slots = slots,
                    allowOccupiedSlots = true,
                    onSelectSlot = { targetSlot ->
                        showSlotPicker = false
                        onMoveApp(app, targetSlot)
                    },
                    onDismiss = { showSlotPicker = false }
                )
            }
        }
    }
}

package com.ogtshadow.voidwisplauncher.dock

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography

@Composable
fun DockSlotPickerDialog(
    app: LauncherApp,
    slots: List<LauncherApp?>,
    allowOccupiedSlots: Boolean,
    onSelectSlot: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val currentSlot = slots.indexOfFirst { it?.stableKey == app.stableKey }
    val centerPage = DOCK_SLOTS_PER_PAGE until DOCK_SLOTS_PER_PAGE * 2
    val leftPage = 0 until DOCK_SLOTS_PER_PAGE
    val rightPage = DOCK_SLOTS_PER_PAGE * 2 until DOCK_SLOT_COUNT
    val selectionOrder = centerPage.toList() + leftPage.toList() + rightPage.toList()
    val selectableSlots = selectionOrder.filter { index ->
        index != currentSlot && (allowOccupiedSlots || slots[index] == null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dock_choose_slot)) },
        text = {
            if (selectableSlots.isEmpty()) {
                Text(stringResource(R.string.dock_no_empty_slots))
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(
                        max = LauncherDimensions.dockSlotDialogMaxHeight
                    )
                ) {
                    items(selectableSlots, key = { it }) { index ->
                        TextButton(
                            onClick = { onSelectSlot(index) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = stringResource(R.string.dock_slot_label, index + 1),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                slots[index]?.let { occupant ->
                                    Text(
                                        text = occupant.label,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = LauncherTypography.label
                                    )
                                }
                            }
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

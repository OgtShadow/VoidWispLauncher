package com.ogtshadow.voidwisplauncher.apps

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions

/** Wybór jednej aplikacji z listy. [clearLabel] dodaje na górze pozycję „bez wyboru". */
@Composable
fun AppSelectionDialog(
    title: String,
    apps: List<LauncherApp>,
    emptyMessage: String,
    onSelect: (LauncherApp) -> Unit,
    onDismiss: () -> Unit,
    clearLabel: String? = null,
    onClear: () -> Unit = {}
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
                    if (clearLabel != null) {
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

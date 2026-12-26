package com.ogtshadow.voidwisplauncher.apps

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.ogtshadow.voidwisplauncher.R

/** Edycja tagów aplikacji — z menu na liście i z ustawień. */
@Composable
fun AppTagsDialog(
    app: LauncherApp,
    tags: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(app.stableKey) { mutableStateOf(tags.joinToString(", ")) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.label) },
        text = {
            TextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(stringResource(R.string.app_tags_input)) }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text.split(',').map(String::trim).filter(String::isNotBlank)) }
            ) {
                Text(stringResource(R.string.app_tags_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

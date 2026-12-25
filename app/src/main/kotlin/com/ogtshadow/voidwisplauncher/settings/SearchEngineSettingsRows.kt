package com.ogtshadow.voidwisplauncher.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.search.SearchEngine
import com.ogtshadow.voidwisplauncher.search.SearchEngineError
import com.ogtshadow.voidwisplauncher.search.searchEngineFromInput
import com.ogtshadow.voidwisplauncher.search.validateSearchEngine
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography

/** Wyszukiwarka na liście; dotknięcie ustawia ją jako domyślną (`S4`). */
@Composable
internal fun SearchEngineRow(
    engine: SearchEngine,
    isDefault: Boolean,
    onSelect: () -> Unit,
    onEdit: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LauncherDimensions.minimumTouchTarget)
            .clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = isDefault, onClick = onSelect)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = LauncherSpacing.s)
        ) {
            Text(
                text = engine.name,
                color = MaterialTheme.colorScheme.onSurface,
                style = LauncherTypography.body
            )
            Text(
                text = stringResource(R.string.settings_search_engine_prefix, engine.key),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = LauncherTypography.label
            )
        }
        if (onEdit != null) {
            TextButton(onClick = onEdit) {
                Text(stringResource(R.string.settings_change))
            }
        }
    }
}

/**
 * Formularz własnej wyszukiwarki (`S3`).
 *
 * @param edited edytowana wyszukiwarka; `null` — nowa.
 * @param takenKeys skróty, których nie można użyć.
 */
@Composable
internal fun SearchEngineDialog(
    edited: SearchEngine?,
    takenKeys: Set<String>,
    onSave: (SearchEngine) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(edited?.name.orEmpty()) }
    var key by remember { mutableStateOf(edited?.key.orEmpty()) }
    var template by remember { mutableStateOf(edited?.template.orEmpty()) }
    // Błąd dopiero po próbie zapisu — pusty formularz nie zaczyna od wytykania braków.
    var error by remember { mutableStateOf<SearchEngineError?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (edited == null) R.string.settings_search_engine_add
                    else R.string.settings_search_engine_edit
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LauncherSpacing.s)
            ) {
                TextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(stringResource(R.string.settings_search_engine_name)) },
                    singleLine = true
                )
                TextField(
                    value = key,
                    onValueChange = { key = it; error = null },
                    label = { Text(stringResource(R.string.settings_search_engine_key)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false
                    )
                )
                TextField(
                    value = template,
                    onValueChange = { template = it; error = null },
                    label = { Text(stringResource(R.string.settings_search_engine_template)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
                val currentError = error
                Text(
                    text = stringResource(
                        currentError?.messageResource ?: R.string.settings_search_engine_template_hint
                    ),
                    color = if (currentError == null) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    style = LauncherTypography.label
                )
                if (edited != null) {
                    TextButton(onClick = onRemove) {
                        Text(stringResource(R.string.settings_search_engine_remove))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val engine = searchEngineFromInput(name, key, template)
                error = validateSearchEngine(engine, takenKeys)
                if (error == null) onSave(engine)
            }) {
                Text(stringResource(R.string.app_tags_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private val SearchEngineError.messageResource: Int
    get() = when (this) {
        SearchEngineError.NAME -> R.string.settings_search_engine_error_name
        SearchEngineError.KEY -> R.string.settings_search_engine_error_key
        SearchEngineError.KEY_TAKEN -> R.string.settings_search_engine_error_key_taken
        SearchEngineError.TEMPLATE -> R.string.settings_search_engine_error_template
    }

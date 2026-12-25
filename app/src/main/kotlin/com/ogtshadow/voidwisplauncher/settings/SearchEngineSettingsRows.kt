package com.ogtshadow.voidwisplauncher.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.search.SearchEngine
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography

/** Wyszukiwarka na liście; dotknięcie ustawia ją jako domyślną (`S4`). */
@Composable
internal fun SearchEngineRow(
    engine: SearchEngine,
    isDefault: Boolean,
    onSelect: () -> Unit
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
    }
}

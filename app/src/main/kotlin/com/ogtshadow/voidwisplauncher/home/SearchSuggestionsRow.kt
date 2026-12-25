package com.ogtshadow.voidwisplauncher.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing

/**
 * Rząd pod pustym polem, w miejscu akcji AI / Google / Sklep Play: „Wklej” (`U7`)
 * i ostatnie wyszukiwania (`U6`).
 */
@Composable
internal fun SearchSuggestionsRow(
    canPaste: Boolean,
    onPaste: () -> Unit,
    history: List<String>,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = LauncherSpacing.s)
    ) {
        if (canPaste) {
            TextButton(
                onClick = onPaste,
                contentPadding = PaddingValues(horizontal = LauncherSpacing.s)
            ) {
                Text(text = stringResource(R.string.search_paste), maxLines = 1)
            }
        }
        history.forEach { text ->
            key(text) {
                TextButton(
                    onClick = { onSelect(text) },
                    contentPadding = PaddingValues(horizontal = LauncherSpacing.s)
                ) {
                    Text(
                        text = text,
                        modifier = Modifier.widthIn(max = LauncherDimensions.searchSuggestionMaxWidth),
                        color = LauncherColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

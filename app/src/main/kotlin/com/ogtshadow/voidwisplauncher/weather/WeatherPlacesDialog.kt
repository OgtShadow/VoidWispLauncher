package com.ogtshadow.voidwisplauncher.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography

/** Wybór i usuwanie miejsc oraz nazwa bieżącej lokalizacji — wszystko poza samą pogodą. */
@Composable
internal fun WeatherPlacesDialog(
    state: WeatherUiState,
    onSelectCurrent: () -> Unit,
    onSelectFavorite: (WeatherLocation) -> Unit,
    onRemoveFavorite: (WeatherLocation) -> Unit,
    onAddLocation: () -> Unit,
    onToggleLocationName: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.weather_places)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                PlaceRow(
                    name = stringResource(R.string.weather_current_location),
                    selected = state.selectedLocationId == null,
                    onSelect = onSelectCurrent
                )
                state.favorites.forEach { location ->
                    PlaceRow(
                        name = location.name,
                        selected = state.selectedLocationId == location.id,
                        onSelect = { onSelectFavorite(location) },
                        onRemove = { onRemoveFavorite(location) }
                    )
                }
                PlacesButton(stringResource(R.string.weather_add_location), onAddLocation)
                PlacesButton(
                    stringResource(
                        if (state.locationNameEnabled) R.string.weather_disable_location_name
                        else R.string.weather_enable_location_name
                    ),
                    onToggleLocationName
                )
                if (state.locationNameError) {
                    Text(
                        stringResource(R.string.weather_location_name_error),
                        color = MaterialTheme.colorScheme.error,
                        style = LauncherTypography.label
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}

@Composable
private fun PlaceRow(
    name: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onRemove: (() -> Unit)? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = LauncherDimensions.minimumTouchTarget)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = null)
            Text(
                name,
                modifier = Modifier.padding(start = LauncherSpacing.m),
                color = MaterialTheme.colorScheme.onSurface,
                style = LauncherTypography.body
            )
        }
        if (onRemove != null) {
            val description = stringResource(R.string.weather_remove_location, name)
            TextButton(
                onClick = onRemove,
                modifier = Modifier.semantics { contentDescription = description },
                contentPadding = PaddingValues(horizontal = LauncherSpacing.s)
            ) {
                Text(stringResource(R.string.remove))
            }
        }
    }
}

@Composable
private fun PlacesButton(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = LauncherSpacing.s)) {
        Text(text)
    }
}

/** Wyszukiwanie miejscowości i dodanie jej do ulubionych. */
@Composable
internal fun WeatherLocationDialog(
    state: WeatherUiState,
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit,
    onAdd: (WeatherLocation) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.weather_add_location)) },
        text = {
            Column {
                TextField(
                    value = query,
                    onValueChange = {
                        query = it
                        searched = false
                        onSearch("")
                    },
                    label = { Text(stringResource(R.string.weather_location_search)) },
                    singleLine = true
                )
                TextButton(
                    onClick = {
                        searched = true
                        onSearch(query)
                    },
                    enabled = query.trim().length >= 2
                ) {
                    Text(stringResource(R.string.weather_search))
                }
                when {
                    state.searchLoading -> CircularProgressIndicator()
                    state.searchError -> Text(
                        stringResource(R.string.weather_search_error),
                        color = MaterialTheme.colorScheme.error
                    )
                    searched && state.searchResults.isEmpty() ->
                        Text(stringResource(R.string.weather_no_results))
                    else -> LazyColumn(
                        modifier = Modifier.heightIn(max = LauncherDimensions.appSelectionDialogMaxHeight)
                    ) {
                        items(state.searchResults, key = { it.id }) { location ->
                            Text(
                                location.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = LauncherDimensions.minimumTouchTarget)
                                    .clickable { onAdd(location) }
                                    .padding(vertical = LauncherSpacing.s),
                                style = LauncherTypography.body
                            )
                        }
                    }
                }
                val geocoding = stringResource(R.string.weather_attribution_geocoding)
                val license = stringResource(R.string.weather_attribution_geocoding_license)
                val linkStyles = mutedLinkStyles()
                Text(
                    buildAnnotatedString {
                        withLink(LinkAnnotation.Url("https://open-meteo.com/en/docs/geocoding-api", linkStyles)) {
                            append(geocoding)
                        }
                        append(" · ")
                        withLink(LinkAnnotation.Url("https://creativecommons.org/licenses/by-nc/4.0/", linkStyles)) {
                            append(license)
                        }
                    },
                    modifier = Modifier.padding(top = LauncherSpacing.m),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = LauncherTypography.label
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

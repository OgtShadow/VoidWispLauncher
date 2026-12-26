package com.ogtshadow.voidwisplauncher.weather

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography
import java.text.DateFormat
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Date
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun WeatherScreen(
    state: WeatherUiState,
    onBack: () -> Unit,
    onSelectCurrent: () -> Unit,
    onSelectFavorite: (WeatherLocation) -> Unit,
    onRemoveFavorite: (WeatherLocation) -> Unit,
    onSearch: (String) -> Unit,
    onAddFavorite: (WeatherLocation) -> Unit,
    onRequestLocation: () -> Unit,
    onSetLocationNameEnabled: (Boolean) -> Unit
) {
    var searching by remember { mutableStateOf(false) }
    var confirmingLocationName by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(Instant.now()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = Instant.now()
                delay(DateUtils.MINUTE_IN_MILLIS)
            }
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    BackHandler(enabled = !searching, onBack = onBack)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = LauncherSpacing.l)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = LauncherSpacing.s)) {
                    Text(stringResource(R.string.settings_back))
                }
                Text(
                    stringResource(R.string.weather_title),
                    modifier = Modifier.padding(start = LauncherSpacing.s),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = LauncherTypography.title
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onSelectCurrent) {
                    Text(
                        stringResource(R.string.weather_current_location),
                        color = if (state.selectedLocationId == null) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
                state.favorites.forEach { location ->
                    TextButton(onClick = { onSelectFavorite(location) }) {
                        Text(
                            location.name,
                            color = if (state.selectedLocationId == location.id) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
                TextButton(onClick = {
                    onSearch("")
                    searching = true
                }) {
                    Text(stringResource(R.string.weather_add_location), maxLines = 1)
                }
            }

            if (state.storageError) {
                Text(
                    stringResource(R.string.weather_storage_error),
                    color = MaterialTheme.colorScheme.error,
                    style = LauncherTypography.label
                )
            }
            val selected = state.favorites.firstOrNull { it.id == state.selectedLocationId }
            if (selected != null) {
                TextButton(onClick = { onRemoveFavorite(selected) }) {
                    Text(stringResource(R.string.weather_remove_location))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                when (val result = state.screen) {
                    WeatherResult.Loading -> CircularProgressIndicator()
                    is WeatherResult.Error -> WeatherErrorContent(
                        reason = result.reason,
                        onRequestLocation = onRequestLocation,
                        onRetry = {
                            if (selected == null) onSelectCurrent() else onSelectFavorite(selected)
                        }
                    )
                    is WeatherResult.Available -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(LauncherSpacing.s)
                    ) {
                        Text(
                            result.locationName ?: stringResource(R.string.weather_current_location),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            style = LauncherTypography.title
                        )
                        WeatherIcon(result.forecast.weatherCode, result.forecast.isDay)
                        Text(
                            stringResource(
                                R.string.temperature_celsius,
                                result.forecast.temperatureCelsius.roundToInt()
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            style = LauncherTypography.clock
                        )
                        Text(
                            stringResource(weatherDescription(result.forecast.weatherCode)),
                            color = MaterialTheme.colorScheme.onBackground,
                            style = LauncherTypography.body
                        )
                        val precipitation = result.forecast.currentPrecipitation(now)
                        Text(
                            if (precipitation != null) stringResource(R.string.weather_precipitation, precipitation)
                            else stringResource(R.string.weather_precipitation_unavailable),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = LauncherTypography.label
                        )
                        if (result.cached) {
                            Text(
                                stringResource(
                                    R.string.weather_cached,
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
                                        .format(Date(result.forecast.updatedAtMillis))
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                style = LauncherTypography.label
                            )
                        }
                        if (result.refreshError == WeatherError.LOCATION_PERMISSION) {
                            Text(
                                stringResource(R.string.weather_location_privacy),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                style = LauncherTypography.label
                            )
                            TextButton(onClick = onRequestLocation) {
                                Text(stringResource(R.string.weather_allow_location))
                            }
                        } else if (result.refreshError != null) {
                            Text(
                                stringResource(
                                    when (result.refreshError) {
                                        WeatherError.STORAGE_ERROR -> R.string.weather_storage_error
                                        WeatherError.LOCATION_UNAVAILABLE ->
                                            R.string.weather_location_unavailable
                                        else -> R.string.weather_refresh_failed
                                    }
                                ),
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                style = LauncherTypography.label
                            )
                            TextButton(onClick = {
                                if (selected == null) onSelectCurrent() else onSelectFavorite(selected)
                            }) {
                                Text(stringResource(R.string.weather_retry))
                            }
                        }
                        if (state.selectedLocationId == null && state.locationNameError) {
                            Text(
                                stringResource(R.string.weather_location_name_error),
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                style = LauncherTypography.label
                            )
                        }
                    }
                }
            }

            val available = state.screen as? WeatherResult.Available
            if (available != null) {
                Text(
                    stringResource(R.string.weather_hourly_title),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = LauncherTypography.body
                )
                val intervals = available.forecast.nextTwoHourIntervals(now)
                if (intervals.isEmpty()) {
                    Text(
                        stringResource(R.string.weather_hourly_unavailable),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = LauncherTypography.label
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = LauncherSpacing.m),
                        horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.l)
                    ) {
                        intervals.forEach { interval ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(LauncherSpacing.s)
                            ) {
                                val timeFormat = DateTimeFormatter.ofPattern("HH:mm", locale)
                                Text(
                                    stringResource(
                                        R.string.weather_hourly_interval,
                                        interval.start.atZone(available.forecast.timezone).format(timeFormat),
                                        interval.end.atZone(available.forecast.timezone).format(timeFormat)
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    style = LauncherTypography.label
                                )
                                if (interval.weatherCode != null && interval.isDay != null) {
                                    WeatherIcon(interval.weatherCode, interval.isDay)
                                }
                                Text(
                                    interval.temperatureCelsius?.let {
                                        stringResource(R.string.temperature_celsius, it)
                                    } ?: stringResource(R.string.weather_value_unavailable),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    style = LauncherTypography.label
                                )
                                Text(
                                    interval.precipitationProbability?.let {
                                        stringResource(R.string.weather_precipitation, it)
                                    } ?: stringResource(R.string.weather_precipitation_unavailable),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = LauncherTypography.label
                                )
                            }
                        }
                    }
                }
            }
            if (available != null && available.forecast.daily.isNotEmpty()) {
                Text(
                    stringResource(R.string.weather_daily_title),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = LauncherTypography.body
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = LauncherSpacing.m),
                    horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.l)
                ) {
                    available.forecast.daily.forEach { day ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(LauncherSpacing.s)
                        ) {
                            Text(
                                day.date.format(
                                    DateTimeFormatter.ofPattern("EEE dd/MM", locale)
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                style = LauncherTypography.label
                            )
                            WeatherIcon(day.weatherCode)
                            Text(
                                stringResource(
                                    R.string.weather_daily_temperatures,
                                    day.maximumCelsius.roundToInt(),
                                    day.minimumCelsius.roundToInt()
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                style = LauncherTypography.label
                            )
                            val dayProbability = available.forecast.dailyPrecipitation(day.date, true)
                            val nightProbability = available.forecast.dailyPrecipitation(day.date, false)
                            if (dayProbability != null) {
                                Text(
                                    stringResource(R.string.weather_day_precipitation, dayProbability),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = LauncherTypography.label
                                )
                            }
                            if (nightProbability != null) {
                                Text(
                                    stringResource(R.string.weather_night_precipitation, nightProbability),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = LauncherTypography.label
                                )
                            }
                            if (dayProbability == null && nightProbability == null) {
                                Text(
                                    stringResource(R.string.weather_precipitation_unavailable),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = LauncherTypography.label
                                )
                            }
                        }
                    }
                }
            } else if (available != null) {
                Text(
                    stringResource(R.string.weather_no_daily_forecast),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = LauncherTypography.label
                )
            }
            if (state.selectedLocationId == null && (available != null || state.locationNameEnabled)) {
                TextButton(onClick = {
                    if (state.locationNameEnabled) onSetLocationNameEnabled(false)
                    else confirmingLocationName = true
                }) {
                    Text(
                        stringResource(
                            if (state.locationNameEnabled) R.string.weather_disable_location_name
                            else R.string.weather_enable_location_name
                        )
                    )
                }
            }
            val source = stringResource(R.string.weather_attribution_source)
            val license = stringResource(R.string.weather_attribution_license)
            val geocoding = stringResource(R.string.weather_attribution_geocoding)
            val geocodingLicense = stringResource(R.string.weather_attribution_geocoding_license)
            val changes = stringResource(R.string.weather_attribution_changes)
            Text(
                buildAnnotatedString {
                    withLink(LinkAnnotation.Url("https://open-meteo.com/")) { append(source) }
                    append(" · ")
                    withLink(LinkAnnotation.Url("https://creativecommons.org/licenses/by/4.0/")) {
                        append(license)
                    }
                    append("\n")
                    withLink(LinkAnnotation.Url("https://open-meteo.com/en/docs/geocoding-api")) {
                        append(geocoding)
                    }
                    append(" · ")
                    withLink(LinkAnnotation.Url("https://creativecommons.org/licenses/by-nc/4.0/")) {
                        append(geocodingLicense)
                    }
                    append("\n")
                    append(changes)
                },
                modifier = Modifier.padding(vertical = LauncherSpacing.m),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = LauncherTypography.label
            )
        }
    }

    if (searching) {
        WeatherLocationDialog(
            state = state,
            onDismiss = { searching = false },
            onSearch = onSearch,
            onAdd = {
                onAddFavorite(it)
                searching = false
            }
        )
    }
    if (confirmingLocationName) {
        AlertDialog(
            onDismissRequest = { confirmingLocationName = false },
            title = { Text(stringResource(R.string.weather_location_name_title)) },
            text = { Text(stringResource(R.string.weather_location_name_privacy)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingLocationName = false
                    onSetLocationNameEnabled(true)
                }) { Text(stringResource(R.string.weather_allow_location)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingLocationName = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun WeatherErrorContent(
    reason: WeatherError,
    onRequestLocation: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LauncherSpacing.m)
    ) {
        if (reason == WeatherError.NO_FAVORITES) {
            Text(
                stringResource(R.string.weather_not_found),
                color = MaterialTheme.colorScheme.error,
                style = LauncherTypography.title
            )
        }
        Text(
            stringResource(
                when (reason) {
                    WeatherError.NO_FAVORITES -> R.string.weather_no_favorites
                    WeatherError.OFFLINE_NO_CACHE -> R.string.weather_offline_no_cache
                    WeatherError.LOCATION_PERMISSION -> R.string.weather_location_privacy
                    WeatherError.LOCATION_UNAVAILABLE -> R.string.weather_location_unavailable
                    WeatherError.SERVICE_UNAVAILABLE -> R.string.weather_service_unavailable
                    WeatherError.STORAGE_ERROR -> R.string.weather_storage_error
                }
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            style = LauncherTypography.body
        )
        TextButton(onClick = if (reason == WeatherError.LOCATION_PERMISSION) onRequestLocation else onRetry) {
            Text(
                stringResource(
                    if (reason == WeatherError.LOCATION_PERMISSION) {
                        R.string.weather_allow_location
                    } else {
                        R.string.weather_retry
                    }
                )
            )
        }
    }
}

@Composable
private fun WeatherLocationDialog(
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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

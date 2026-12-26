package com.ogtshadow.voidwisplauncher.weather

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Okna otwierane z ekranu pogody; naraz jest najwyżej jedno. */
private enum class WeatherDialog { PLACES, SEARCH, LOCATION_NAME, LOCATION_PERMISSION }

/**
 * Ekran pogody: temperatura jako jedyny duży element, pod nią najbliższa doba i kolejne dni.
 * Wszystko, co służy do zarządzania miejscami, jest w oknie „Lokalizacje".
 */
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
    var dialog by remember { mutableStateOf<WeatherDialog?>(null) }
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
    val selected = state.favorites.firstOrNull { it.id == state.selectedLocationId }
    val available = state.screen as? WeatherResult.Available
    fun retry() {
        if (selected == null) onSelectCurrent() else onSelectFavorite(selected)
    }

    BackHandler(enabled = dialog == null, onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = LauncherSpacing.l)
    ) {
        WeatherTopBar(
            // Ulubione mają w nazwie też region i kraj; w nagłówku wystarcza miejscowość.
            placeName = (selected?.name ?: available?.locationName)?.substringBefore(',')
                ?: stringResource(R.string.weather_current_location),
            onBack = onBack,
            onOpenPlaces = { dialog = WeatherDialog.PLACES }
        )
        if (available == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                val error = state.screen as? WeatherResult.Error
                if (error == null) {
                    CircularProgressIndicator()
                } else {
                    WeatherErrorContent(
                        reason = error.reason,
                        onRequestLocation = onRequestLocation,
                        onRetry = ::retry
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = LauncherSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(LauncherSpacing.xxl)
            ) {
                CurrentWeather(
                    weather = available,
                    storageError = state.storageError,
                    now = now,
                    locale = locale,
                    onAllowLocation = { dialog = WeatherDialog.LOCATION_PERMISSION },
                    onRetry = ::retry
                )
                HourlyForecast(available.forecast, now, locale)
                DailyForecast(available.forecast, locale)
                WeatherAttribution()
            }
        }
    }

    when (dialog) {
        WeatherDialog.PLACES -> WeatherPlacesDialog(
            state = state,
            onSelectCurrent = {
                onSelectCurrent()
                dialog = null
            },
            onSelectFavorite = { location ->
                onSelectFavorite(location)
                dialog = null
            },
            onRemoveFavorite = onRemoveFavorite,
            onAddLocation = {
                onSearch("")
                dialog = WeatherDialog.SEARCH
            },
            onToggleLocationName = {
                if (state.locationNameEnabled) onSetLocationNameEnabled(false)
                else dialog = WeatherDialog.LOCATION_NAME
            },
            onDismiss = { dialog = null }
        )

        WeatherDialog.SEARCH -> WeatherLocationDialog(
            state = state,
            onDismiss = { dialog = null },
            onSearch = onSearch,
            onAdd = {
                onAddFavorite(it)
                dialog = null
            }
        )

        WeatherDialog.LOCATION_NAME -> ConsentDialog(
            title = stringResource(R.string.weather_location_name_title),
            text = stringResource(R.string.weather_location_name_privacy),
            onAllow = {
                dialog = null
                onSetLocationNameEnabled(true)
            },
            onDismiss = { dialog = null }
        )

        WeatherDialog.LOCATION_PERMISSION -> ConsentDialog(
            title = stringResource(R.string.weather_current_location),
            text = stringResource(R.string.weather_location_privacy),
            onAllow = {
                dialog = null
                onRequestLocation()
            },
            onDismiss = { dialog = null }
        )

        null -> Unit
    }
}

@Composable
private fun WeatherTopBar(placeName: String, onBack: () -> Unit, onOpenPlaces: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = LauncherSpacing.s)) {
            Text(stringResource(R.string.settings_back))
        }
        Text(
            text = placeName,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = LauncherSpacing.s),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = LauncherTypography.title
        )
        TextButton(
            onClick = onOpenPlaces,
            contentPadding = PaddingValues(horizontal = LauncherSpacing.s)
        ) {
            Text(stringResource(R.string.settings_change), maxLines = 1)
        }
    }
}

/** Temperatura, jedna linia opisu i — tylko gdy coś jest nie tak — jedna linia powodu. */
@Composable
private fun CurrentWeather(
    weather: WeatherResult.Available,
    storageError: Boolean,
    now: Instant,
    locale: Locale,
    onAllowLocation: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LauncherSpacing.s)
    ) {
        Text(
            stringResource(R.string.temperature_celsius, weather.forecast.temperatureCelsius.roundToInt()),
            color = MaterialTheme.colorScheme.onBackground,
            style = LauncherTypography.clock
        )
        val description = stringResource(weatherDescription(weather.forecast.weatherCode))
        val precipitation = weather.forecast.widgetPrecipitation(now)
            ?.let { stringResource(R.string.weather_precipitation, it) }
        Text(
            listOfNotNull(description, precipitation).joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = LauncherTypography.body
        )
        if (weather.cached) {
            Text(
                stringResource(
                    R.string.weather_cached,
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
                        .format(Date(weather.forecast.updatedAtMillis))
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = LauncherTypography.label
            )
        }
        when (weather.refreshError) {
            null -> if (storageError) WeatherNotice(R.string.weather_storage_error, isError = true)
            WeatherError.LOCATION_PERMISSION -> {
                WeatherNotice(R.string.weather_no_location_permission, isError = false)
                TextButton(onClick = onAllowLocation) {
                    Text(stringResource(R.string.weather_allow_location))
                }
            }
            WeatherError.LOCATION_UNAVAILABLE -> {
                WeatherNotice(R.string.weather_location_not_found, isError = false)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.weather_retry)) }
            }
            else -> {
                WeatherNotice(
                    if (weather.refreshError == WeatherError.STORAGE_ERROR) {
                        R.string.weather_storage_error
                    } else {
                        R.string.weather_refresh_failed
                    },
                    isError = true
                )
                TextButton(onClick = onRetry) { Text(stringResource(R.string.weather_retry)) }
            }
        }
    }
}

@Composable
private fun WeatherNotice(@StringRes text: Int, isError: Boolean) {
    Text(
        stringResource(text),
        color = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        textAlign = TextAlign.Center,
        style = LauncherTypography.label
    )
}

@Composable
private fun ForecastHeading(@StringRes text: Int) {
    Text(
        stringResource(text),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = LauncherTypography.label
    )
}

/**
 * Szansa opadów bez słowa „Opady" — pełny opis zostaje dla czytnika ekranu.
 *
 * @param showLow czy pokazywać także małą szansę: przy godzinach tak, w wierszach dni nie.
 */
@Composable
private fun PrecipitationText(
    probability: Int?,
    modifier: Modifier = Modifier,
    showLow: Boolean = false
) {
    val shown = probability?.takeIf { showLow || it > MIN_SHOWN_PRECIPITATION }
    val description = shown?.let { stringResource(R.string.weather_precipitation, it) }
    Text(
        text = shown?.let { stringResource(R.string.weather_percent, it) }.orEmpty(),
        modifier = if (description == null) {
            modifier
        } else {
            modifier.semantics { contentDescription = description }
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        style = LauncherTypography.labelTabular
    )
}

@Composable
private fun HourlyForecast(forecast: WeatherForecast, now: Instant, locale: Locale) {
    val intervals = remember(forecast, now) { forecast.nextTwoHourIntervals(now) }
    if (intervals.isEmpty()) return
    val hourFormat = remember(locale) { DateTimeFormatter.ofPattern("H", locale) }
    Column(verticalArrangement = Arrangement.spacedBy(LauncherSpacing.m)) {
        ForecastHeading(R.string.weather_hourly_title)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.l)
        ) {
            intervals.forEach { interval ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(LauncherSpacing.s)
                ) {
                    Text(
                        stringResource(
                            R.string.weather_hourly_interval,
                            interval.start.atZone(forecast.timezone).format(hourFormat),
                            interval.end.atZone(forecast.timezone).format(hourFormat)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = LauncherTypography.labelTabular
                    )
                    if (interval.weatherCode != null && interval.isDay != null) {
                        WeatherIcon(interval.weatherCode, interval.isDay)
                    }
                    Text(
                        interval.temperatureCelsius?.let {
                            stringResource(R.string.weather_degrees, it)
                        } ?: stringResource(R.string.weather_value_unavailable),
                        color = MaterialTheme.colorScheme.onBackground,
                        style = LauncherTypography.body
                    )
                    PrecipitationText(interval.precipitationProbability, showLow = true)
                }
            }
        }
    }
}

@Composable
private fun DailyForecast(forecast: WeatherForecast, locale: Locale) {
    if (forecast.daily.isEmpty()) return
    val dayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE", locale) }
    Column {
        ForecastHeading(R.string.weather_daily_title)
        forecast.daily.forEach { day ->
            val precipitation = remember(forecast, day) {
                listOfNotNull(
                    forecast.dailyPrecipitation(day.date, isDay = true),
                    forecast.dailyPrecipitation(day.date, isDay = false)
                ).maxOrNull()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LauncherDimensions.minimumTouchTarget),
                horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.m),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    day.date.format(dayFormat),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LauncherTypography.body
                )
                PrecipitationText(precipitation)
                WeatherIcon(day.weatherCode)
                Text(
                    stringResource(
                        R.string.weather_daily_temperatures,
                        day.maximumCelsius.roundToInt(),
                        day.minimumCelsius.roundToInt()
                    ),
                    modifier = Modifier.widthIn(min = LauncherDimensions.weatherDayTemperaturesMinWidth),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.End,
                    style = LauncherTypography.labelTabular
                )
            }
        }
    }
}

/** Wymagane przez licencję danych: źródło, licencja i informacja o zmianie. */
@Composable
private fun WeatherAttribution() {
    val source = stringResource(R.string.weather_attribution_source)
    val license = stringResource(R.string.weather_attribution_license)
    val changes = stringResource(R.string.weather_attribution_changes)
    val linkStyles = mutedLinkStyles()
    Text(
        buildAnnotatedString {
            withLink(LinkAnnotation.Url("https://open-meteo.com/", linkStyles)) { append(source) }
            append(" · ")
            withLink(LinkAnnotation.Url("https://creativecommons.org/licenses/by/4.0/", linkStyles)) {
                append(license)
            }
            append(" · ")
            append(changes)
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = LauncherTypography.label
    )
}

/** Podpis źródła ma nie odciągać wzroku od prognozy; że to odnośnik, mówi podkreślenie. */
@Composable
internal fun mutedLinkStyles() = TextLinkStyles(
    style = SpanStyle(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textDecoration = TextDecoration.Underline
    )
)

/** Zgoda z pełnym wyjaśnieniem, dokąd trafiają dane — zawsze przed włączeniem. */
@Composable
private fun ConsentDialog(title: String, text: String, onAllow: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(onClick = onAllow) { Text(stringResource(R.string.weather_allow_location)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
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

package com.ogtshadow.voidwisplauncher.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.calendar.CalendarEvent
import com.ogtshadow.voidwisplauncher.calendar.upcomingEvents
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography
import com.ogtshadow.voidwisplauncher.weather.WeatherError
import com.ogtshadow.voidwisplauncher.weather.WeatherIcon
import com.ogtshadow.voidwisplauncher.weather.WeatherResult
import com.ogtshadow.voidwisplauncher.weather.widgetPrecipitation
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/** Pionowe przeciąganie, które otwiera i zamyka panel z wydarzeniami. */
@Composable
internal fun Modifier.eventsPanelDrag(panel: EventsPanelState, enabled: Boolean = true): Modifier {
    val minimumVelocity = LocalViewConfiguration.current.minimumFlingVelocity
    return draggable(
        state = rememberDraggableState(panel::drag),
        orientation = Orientation.Vertical,
        enabled = enabled,
        onDragStopped = { velocity -> panel.settle(velocity, minimumVelocity) }
    )
}

/**
 * Widżet z godziną, datą i pogodą. Pociągnięty w dół składa się w jeden rząd i pokazuje pod nim
 * najbliższe wydarzenia (docs/done/HOME_EVENTS_PLAN.md).
 *
 * Zajmuje cały obszar nad paskiem aplikacji, bo sam liczy swoje miejsce; dotyk łapie tylko karta.
 *
 * @param events `null` — pierwszy odczyt kalendarza jeszcze trwa.
 * @param centerHeight wysokość, na której wyśrodkowany jest zwinięty widżet.
 * @param windowTop górna krawędź zwiniętego okna aplikacji.
 */
@Composable
internal fun LauncherHeader(
    homeUiState: HomeUiState,
    weather: WeatherResult,
    calendarActive: Boolean,
    events: List<CalendarEvent>?,
    panel: EventsPanelState,
    dragEnabled: Boolean,
    centerHeight: Dp,
    windowTop: Dp,
    onShowAlarms: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeatherApp: () -> Unit,
    onOpenEvent: (CalendarEvent) -> Unit,
    onOpenCalendarSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(LauncherDimensions.dialogCornerRadius)
    val panelVisible = panel.isVisible
    val actionLabel = stringResource(
        if (panelVisible) R.string.home_events_hide else R.string.home_events_show
    )
    // Wysokości z ostatniego pomiaru karty. Zwykłe pole, nie stan: pozycję liczy ten sam przebieg.
    val heights = remember { IntArray(2) }
    Layout(
        content = {
            // Ukryty widok znika też z drzewa dostępności, inaczej TalkBack czytałby datę dwa razy.
            CollapsedHeader(
                homeUiState,
                weather,
                onShowAlarms,
                onOpenCalendar,
                onOpenWeatherApp,
                Modifier.hiddenFromAccessibility(panel.showsEvents)
            )
            if (panelVisible) {
                Column(
                    modifier = Modifier
                        .hiddenFromAccessibility(!panel.showsEvents)
                        .padding(LauncherSpacing.s)
                ) {
                    CompactHeaderRow(
                        homeUiState,
                        weather,
                        onShowAlarms,
                        onOpenCalendar,
                        onOpenWeatherApp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(LauncherDimensions.dividerThickness)
                            .background(LauncherColors.divider)
                    )
                    EventRows(
                        calendarActive = calendarActive,
                        events = events,
                        timeText = homeUiState.timeText,
                        onOpenEvent = onOpenEvent,
                        onOpenCalendarSettings = onOpenCalendarSettings
                    )
                }
            }
        },
        modifier = modifier
            .layout { measurable, constraints ->
                val card = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val top = eventsPanelTop(
                    progress = panel.progress,
                    collapsedHeight = heights[0],
                    expandedHeight = heights[1],
                    center = centerHeight.roundToPx(),
                    bottomLimit = windowTop.roundToPx(),
                    margin = LauncherSpacing.s.roundToPx()
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    card.place((constraints.maxWidth - card.width) / 2, top)
                }
            }
            .clip(shape)
            .background(LauncherColors.panelBackground)
            .border(LauncherDimensions.dividerThickness, LauncherColors.divider, shape)
            .eventsPanelDrag(panel, enabled = dragEnabled)
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(actionLabel) {
                        if (panelVisible) panel.close() else panel.open()
                        true
                    }
                )
            }
    ) { measurables, constraints ->
        val collapsedWidth =
            (constraints.maxWidth * LauncherDimensions.headerWindowWidthFraction).roundToInt()
        val expandedWidth =
            (constraints.maxWidth * LauncherDimensions.appWindowWidthFraction).roundToInt()
        val collapsed = measurables[0].measure(
            Constraints(
                minWidth = collapsedWidth,
                maxWidth = collapsedWidth,
                maxHeight = centerHeight.roundToPx() * 2
            )
        )
        val expanded = measurables.getOrNull(1)?.measure(
            Constraints(
                minWidth = expandedWidth,
                maxWidth = expandedWidth,
                maxHeight = (constraints.maxHeight - LauncherSpacing.s.roundToPx() * 2)
                    .coerceAtLeast(0)
            )
        )
        heights[0] = collapsed.height
        heights[1] = expanded?.height ?: collapsed.height
        // Przy jednym wydarzeniu wysokość prawie się nie zmienia, a gest nadal potrzebuje drogi.
        panel.dragRangePx = maxOf(
            (heights[1] - heights[0]).toFloat(),
            LauncherDimensions.searchPullThreshold.toPx()
        )
        val progress = if (expanded == null) 0f else panel.progress
        val width = lerp(collapsedWidth, expandedWidth, progress)
        val height = lerp(heights[0], heights[1], progress)
        layout(width, height) {
            // Naraz jest tylko jeden widok, więc dotyk nie trafia w ukryty.
            if (expanded == null || progress < EVENTS_PANEL_SWITCH) {
                collapsed.placeWithLayer((width - collapsed.width) / 2, 0) {
                    alpha = 1f - progress / EVENTS_PANEL_SWITCH
                    scaleX = 1f - progress
                    scaleY = 1f - progress
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
            } else {
                expanded.placeWithLayer((width - expanded.width) / 2, 0) {
                    alpha = eventsPanelContentAlpha(progress)
                }
            }
        }
    }
}

private fun Modifier.hiddenFromAccessibility(hidden: Boolean): Modifier =
    if (hidden) clearAndSetSemantics {} else this

/** Zwykły widok: duża godzina, pod nią data i pogoda. */
@Composable
private fun CollapsedHeader(
    homeUiState: HomeUiState,
    weather: WeatherResult,
    onShowAlarms: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeatherApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.padding(LauncherSpacing.s)) {
        val textMeasurer = rememberTextMeasurer()
        // Pomiar tylko przy zmianie godziny, nie przy każdej rekompozycji nagłówka.
        val measuredWidth = remember(textMeasurer, homeUiState.timeText) {
            textMeasurer.measure(
                text = homeUiState.timeText,
                style = LauncherTypography.clock,
                maxLines = 1
            ).size.width
        }
        val availableWidth = with(LocalDensity.current) { maxWidth.toPx() }
        val clockScale = if (measuredWidth > 0) {
            (availableWidth / measuredWidth).coerceAtMost(1f)
        } else {
            1f
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LauncherDimensions.minimumTouchTarget)
                    .clickable(onClick = onShowAlarms),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = homeUiState.timeText,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    style = LauncherTypography.clock.copy(
                        fontSize = LauncherTypography.clock.fontSize * clockScale,
                        lineHeight = LauncherTypography.clock.lineHeight * clockScale
                    )
                )
            }
            Spacer(modifier = Modifier.height(LauncherSpacing.xs))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                HeaderZone(
                    onClick = onOpenCalendar,
                    modifier = Modifier.weight(LauncherDimensions.headerDateZoneFraction)
                ) {
                    Text(
                        text = homeUiState.dateText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        style = LauncherTypography.label
                    )
                }
                HeaderZone(
                    onClick = onOpenWeatherApp,
                    modifier = Modifier.weight(1f - LauncherDimensions.headerDateZoneFraction)
                ) {
                    WidgetWeather(
                        weather = weather,
                        timeText = homeUiState.timeText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        showStatus = true
                    )
                }
            }
        }
    }
}

/** Widok przy otwartym panelu: godzina, data i pogoda w jednym rzędzie i jednym stylu. */
@Composable
private fun CompactHeaderRow(
    homeUiState: HomeUiState,
    weather: WeatherResult,
    onShowAlarms: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeatherApp: () -> Unit
) {
    val color = MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        HeaderZone(onClick = onShowAlarms, modifier = Modifier.weight(1f)) {
            Text(
                text = homeUiState.timeText,
                color = color,
                textAlign = TextAlign.Center,
                style = LauncherTypography.labelTabular
            )
        }
        HeaderZone(onClick = onOpenCalendar, modifier = Modifier.weight(1f)) {
            Text(
                text = homeUiState.dateText,
                color = color,
                textAlign = TextAlign.Center,
                style = LauncherTypography.labelTabular
            )
        }
        HeaderZone(onClick = onOpenWeatherApp, modifier = Modifier.weight(1f)) {
            WidgetWeather(
                weather = weather,
                timeText = homeUiState.timeText,
                color = color,
                showStatus = false
            )
        }
    }
}

@Composable
private fun HeaderZone(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = LauncherDimensions.minimumTouchTarget)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** @param showStatus czy pod temperaturą pokazać, że prognoza jest zapisana albo nieodświeżona. */
@Composable
private fun WidgetWeather(
    weather: WeatherResult,
    timeText: String,
    color: Color,
    showStatus: Boolean
) {
    when (weather) {
        WeatherResult.Loading -> Text(
            stringResource(R.string.weather_loading),
            color = color,
            textAlign = TextAlign.Center,
            style = LauncherTypography.label
        )
        is WeatherResult.Error -> Text(
            stringResource(
                when (weather.reason) {
                    WeatherError.NO_FAVORITES -> R.string.weather_not_found
                    WeatherError.LOCATION_PERMISSION -> R.string.weather_missing_location_permission
                    WeatherError.LOCATION_UNAVAILABLE -> R.string.weather_missing_location
                    WeatherError.OFFLINE_NO_CACHE -> R.string.weather_missing_forecast
                    WeatherError.SERVICE_UNAVAILABLE,
                    WeatherError.STORAGE_ERROR -> R.string.weather_error_short
                }
            ),
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            style = LauncherTypography.label
        )
        is WeatherResult.Available -> Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WeatherIcon(
                    weather.forecast.weatherCode,
                    weather.forecast.isDay,
                    LauncherDimensions.weatherWidgetIconSize
                )
                // Bieżąca godzina prognozy zmienia się najwyżej co minutę — razem z
                // tekstem zegara — więc tylko wtedy liczymy ją od nowa.
                val precipitation = remember(weather.forecast, timeText) {
                    weather.forecast.widgetPrecipitation(Instant.now())
                }
                Text(
                    if (precipitation != null) {
                        stringResource(
                            R.string.weather_widget_temperature_and_precipitation,
                            weather.forecast.temperatureCelsius.roundToInt(),
                            precipitation
                        )
                    } else {
                        stringResource(
                            R.string.temperature_celsius,
                            weather.forecast.temperatureCelsius.roundToInt()
                        )
                    },
                    color = color,
                    style = LauncherTypography.labelTabular
                )
            }
            if (showStatus) Spacer(modifier = Modifier.height(LauncherSpacing.xs))
            // Brak lokalizacji to nie błąd odświeżenia: widget pokazuje wtedy
            // zapisaną albo ulubioną, a powód jest na ekranie pogody.
            val refreshFailed = weather.refreshError != null &&
                weather.refreshError != WeatherError.LOCATION_PERMISSION &&
                weather.refreshError != WeatherError.LOCATION_UNAVAILABLE
            if (showStatus && weather.cached) {
                Text(
                    stringResource(
                        if (refreshFailed) R.string.weather_refresh_failed_short
                        else R.string.weather_cached_short
                    ),
                    color = if (refreshFailed) {
                        MaterialTheme.colorScheme.error
                    } else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = LauncherTypography.label
                )
            }
        }
    }
}

@Composable
private fun EventRows(
    calendarActive: Boolean,
    events: List<CalendarEvent>?,
    timeText: String,
    onOpenEvent: (CalendarEvent) -> Unit,
    onOpenCalendarSettings: () -> Unit
) {
    // Godzina jest kluczem, żeby zakończone wydarzenia znikały razem z tyknięciem zegara.
    val upcoming = remember(events, timeText) {
        events?.let { upcomingEvents(it, Instant.now(), ZoneId.systemDefault()) }
    }
    when {
        !calendarActive -> EventRow(onClick = onOpenCalendarSettings) {
            EventMessage(stringResource(R.string.home_events_enable))
        }
        // Jeszcze nie wiadomo, czy coś jest, więc nic nie twierdzimy.
        upcoming == null -> EventRow {}
        upcoming.isEmpty() -> EventRow { EventMessage(stringResource(R.string.home_events_empty)) }
        else -> upcoming.forEach { item ->
            EventRow(onClick = { onOpenEvent(item.event) }) {
                Text(
                    text = item.dateText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    style = LauncherTypography.labelTabular
                )
                Text(
                    text = item.event.title ?: stringResource(R.string.calendar_untitled),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LauncherTypography.label
                )
            }
        }
    }
}

@Composable
private fun EventRow(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LauncherDimensions.minimumTouchTarget)
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = LauncherSpacing.s),
        horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

@Composable
private fun EventMessage(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = LauncherTypography.label
    )
}

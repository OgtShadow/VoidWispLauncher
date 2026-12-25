package com.ogtshadow.voidwisplauncher.weather

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ogtshadow.voidwisplauncher.R
import kotlin.math.roundToInt

/** „3°C, Deszcz, Kraków" — podtytuł wiersza „Pogoda" w wynikach paska (`O7`). */
@Composable
internal fun weatherSearchSummary(weather: WeatherResult): String? {
    val available = weather as? WeatherResult.Available ?: return null
    return listOfNotNull(
        stringResource(R.string.temperature_celsius, available.forecast.temperatureCelsius.roundToInt()),
        stringResource(weatherDescription(available.forecast.weatherCode)),
        available.locationName
    ).joinToString(", ")
}

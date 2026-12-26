package com.ogtshadow.voidwisplauncher.weather

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ogtshadow.voidwisplauncher.storage.startOverWhenCorrupted
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private val Context.weatherDataStore by preferencesDataStore(
    name = "weather",
    corruptionHandler = startOverWhenCorrupted
)

data class WeatherLocation(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double
)

data class DailyWeather(
    val date: LocalDate,
    val weatherCode: Int,
    val maximumCelsius: Double,
    val minimumCelsius: Double
)

data class HourlyWeather(
    val time: Instant,
    val temperatureCelsius: Double?,
    val weatherCode: Int?,
    val isDay: Boolean?,
    val precipitationProbability: Int?
)

data class WeatherForecast(
    val temperatureCelsius: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val daily: List<DailyWeather>,
    val updatedAtMillis: Long,
    val hourly: List<HourlyWeather> = emptyList(),
    val timezone: ZoneId = ZoneId.of("UTC")
)

internal data class TwoHourWeather(
    val start: Instant,
    val end: Instant,
    val temperatureCelsius: Int?,
    val weatherCode: Int?,
    val isDay: Boolean?,
    val precipitationProbability: Int?
)

/** Mniejszej szansy opadów nie pokazujemy — ani w widgecie, ani na ekranie pogody. */
internal const val MIN_SHOWN_PRECIPITATION = 10

internal fun WeatherForecast.currentPrecipitation(now: Instant): Int? =
    hourly.firstOrNull { !it.time.isAfter(now) && now.isBefore(it.time.plus(1, ChronoUnit.HOURS)) }
        ?.precipitationProbability

/**
 * Zapisana prognoza widziana teraz: temperatura i stan nieba z godziny, która właśnie trwa, i dni
 * dopiero nadchodzące. Bez tego prognoza sprzed kilku godzin pokazywałaby poranek po południu.
 */
internal fun WeatherForecast.asOf(now: Instant): WeatherForecast {
    if (now.toEpochMilli() - updatedAtMillis < ChronoUnit.HOURS.duration.toMillis()) return this
    val hour = hourly.firstOrNull { !it.time.isAfter(now) && now.isBefore(it.time.plus(1, ChronoUnit.HOURS)) }
    val today = now.atZone(timezone).toLocalDate()
    return copy(
        temperatureCelsius = hour?.temperatureCelsius ?: temperatureCelsius,
        weatherCode = hour?.weatherCode ?: weatherCode,
        isDay = hour?.isDay ?: isDay,
        daily = daily.filter { it.date > today }
    )
}

internal fun WeatherForecast.widgetPrecipitation(now: Instant): Int? =
    currentPrecipitation(now)?.takeIf { it > MIN_SHOWN_PRECIPITATION }

internal fun WeatherForecast.nextTwoHourIntervals(now: Instant): List<TwoHourWeather> {
    val start = hourly.firstOrNull { now.isBefore(it.time.plus(1, ChronoUnit.HOURS)) }?.time
        ?: return emptyList()
    val byTime = hourly.associateBy { it.time }
    return (0 until 12).mapNotNull { index ->
        val firstTime = start.plus((index * 2).toLong(), ChronoUnit.HOURS)
        val first = byTime[firstTime] ?: return@mapNotNull null
        val second = byTime[firstTime.plus(1, ChronoUnit.HOURS)] ?: return@mapNotNull null
        val temperature = if (first.temperatureCelsius != null && second.temperatureCelsius != null) {
            ((first.temperatureCelsius + second.temperatureCelsius) / 2).roundToInt()
        } else null
        val probability = if (first.precipitationProbability != null && second.precipitationProbability != null) {
            ((first.precipitationProbability + second.precipitationProbability) / 2.0).roundToInt()
        } else null
        TwoHourWeather(
            start = firstTime,
            end = firstTime.plus(2, ChronoUnit.HOURS),
            temperatureCelsius = temperature,
            weatherCode = first.weatherCode,
            isDay = first.isDay,
            precipitationProbability = probability
        )
    }
}

internal fun WeatherForecast.dailyPrecipitation(date: LocalDate, isDay: Boolean): Int? =
    hourly.asSequence()
        .filter { it.time.atZone(timezone).toLocalDate() == date && it.isDay == isDay }
        .mapNotNull { it.precipitationProbability }
        .toList()
        .takeIf { it.isNotEmpty() }
        ?.average()
        ?.roundToInt()

data class StoredWeather(
    val locations: List<WeatherLocation>,
    val cachedForecasts: Map<String, WeatherForecast>,
    val currentLocationName: String? = null,
    val locationNameEnabled: Boolean = false
)

internal const val CURRENT_LOCATION_ID = "current"

internal class WeatherStorageException(cause: Exception) : IOException("Unable to save weather", cause)

internal class WeatherRepository(context: Context) {
    private val dataStore = context.applicationContext.weatherDataStore

    /**
     * Odczyt i parsowanie wszystkich zapisanych prognoz (godzinowe dane na 8 dni dla każdej
     * lokalizacji) — na [Dispatchers.Default], bo wołające ViewModele są na wątku głównym.
     */
    suspend fun load(): StoredWeather = withContext(Dispatchers.Default) {
        val preferences = dataStore.data.first()
        val locations = JSONArray(preferences[LOCATIONS] ?: "[]")
        val forecasts = JSONObject(preferences[FORECASTS] ?: "{}")
        StoredWeather(
            locations = (0 until locations.length()).map { index ->
                val location = locations.getJSONObject(index)
                WeatherLocation(
                    id = location.getString("id"),
                    name = location.getString("name"),
                    latitude = location.getDouble("latitude"),
                    longitude = location.getDouble("longitude")
                )
            },
            cachedForecasts = buildMap {
                forecasts.keys().forEach { id ->
                    // Jeden nieczytelny zapis nie może zabrać pogody wszystkim miejscom; pierwsze
                    // udane pobranie i tak go zastąpi.
                    parseStoredForecast(forecasts.optJSONObject(id))?.let { put(id, it) }
                }
            },
            currentLocationName = forecasts.optJSONObject(CURRENT_LOCATION_ID)
                ?.optString("locationName")
                ?.takeIf { it.isNotBlank() },
            locationNameEnabled = preferences[LOCATION_NAME_ENABLED] ?: false
        )
    }

    suspend fun addLocation(location: WeatherLocation) {
        dataStore.edit { preferences ->
            val locations = JSONArray(preferences[LOCATIONS] ?: "[]")
            if ((0 until locations.length()).none {
                    locations.getJSONObject(it).getString("id") == location.id
                }
            ) {
                locations.put(
                    JSONObject()
                        .put("id", location.id)
                        .put("name", location.name)
                        .put("latitude", location.latitude)
                        .put("longitude", location.longitude)
                )
                preferences[LOCATIONS] = locations.toString()
            }
        }
    }

    suspend fun removeLocation(id: String) {
        dataStore.edit { preferences ->
            val oldLocations = JSONArray(preferences[LOCATIONS] ?: "[]")
            val locations = JSONArray()
            for (index in 0 until oldLocations.length()) {
                val location = oldLocations.getJSONObject(index)
                if (location.getString("id") != id) locations.put(location)
            }
            val forecasts = JSONObject(preferences[FORECASTS] ?: "{}")
            forecasts.remove(id)
            preferences[LOCATIONS] = locations.toString()
            preferences[FORECASTS] = forecasts.toString()
        }
    }

    suspend fun fetchForecast(location: WeatherLocation, cache: Boolean): WeatherForecast {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${location.latitude}&longitude=${location.longitude}" +
            "&current=temperature_2m,weather_code,is_day" +
            "&hourly=temperature_2m,weather_code,is_day,precipitation_probability" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&timeformat=unixtime&forecast_days=8"
        val response = try {
            JSONObject(request(url))
        } catch (exception: JSONException) {
            throw IOException("Invalid weather response", exception)
        }
        val updatedAt = System.currentTimeMillis()
        val forecast = try {
            parseWeatherForecast(response, updatedAt)
        } catch (exception: JSONException) {
            throw IOException("Invalid weather response", exception)
        }
        if (cache) {
            try {
                dataStore.edit { preferences ->
                    val locations = JSONArray(preferences[LOCATIONS] ?: "[]")
                    if (location.id == CURRENT_LOCATION_ID || (0 until locations.length()).any {
                            locations.getJSONObject(it).getString("id") == location.id
                        }
                    ) {
                        val forecasts = JSONObject(preferences[FORECASTS] ?: "{}")
                        forecasts.put(
                            location.id,
                            JSONObject().put("forecast", forecastForCache(response)).put("updatedAt", updatedAt)
                        )
                        preferences[FORECASTS] = forecasts.toString()
                    }
                }
            } catch (exception: IOException) {
                throw WeatherStorageException(exception)
            } catch (exception: JSONException) {
                throw WeatherStorageException(exception)
            }
        }
        return forecast
    }

    suspend fun updateCurrentLocationName(name: String?, updatedAt: Long) {
        dataStore.edit { preferences ->
            val forecasts = JSONObject(preferences[FORECASTS] ?: "{}")
            val entry = forecasts.optJSONObject(CURRENT_LOCATION_ID)
            if (preferences[LOCATION_NAME_ENABLED] == true &&
                entry != null && entry.getLong("updatedAt") == updatedAt
            ) {
                if (name == null) entry.remove("locationName") else entry.put("locationName", name)
                preferences[FORECASTS] = forecasts.toString()
            }
        }
    }

    suspend fun setLocationNameEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[LOCATION_NAME_ENABLED] = enabled
            if (!enabled) {
                val forecasts = JSONObject(preferences[FORECASTS] ?: "{}")
                forecasts.optJSONObject(CURRENT_LOCATION_ID)?.remove("locationName")
                preferences[FORECASTS] = forecasts.toString()
            }
        }
    }

    suspend fun searchLocations(query: String): List<WeatherLocation> {
        val name = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val url = "https://geocoding-api.open-meteo.com/v1/search" +
            "?name=$name&count=10&language=pl&format=json"
        val results = JSONObject(request(url)).optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).map { index ->
            val result = results.getJSONObject(index)
            val locationName = listOfNotNull(
                result.getString("name"),
                result.optString("admin1").takeIf { it.isNotBlank() },
                result.optString("country").takeIf { it.isNotBlank() }
            ).distinct().joinToString(", ")
            WeatherLocation(
                id = result.getLong("id").toString(),
                name = locationName,
                latitude = result.getDouble("latitude"),
                longitude = result.getDouble("longitude")
            )
        }
    }

    private suspend fun request(url: String): String = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("Weather service returned HTTP $status")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        val LOCATIONS = stringPreferencesKey("locations")
        val FORECASTS = stringPreferencesKey("forecasts")
        val LOCATION_NAME_ENABLED = booleanPreferencesKey("location_name_enabled")
    }
}

internal fun parseStoredForecast(entry: JSONObject?): WeatherForecast? = try {
    entry?.let { parseWeatherForecast(it.getJSONObject("forecast"), it.getLong("updatedAt")) }
} catch (exception: JSONException) {
    null
}

internal fun forecastForCache(response: JSONObject): JSONObject = JSONObject()
    .put("current", response.getJSONObject("current"))
    .put("daily", response.getJSONObject("daily"))
    .apply {
        response.optJSONObject("hourly")?.let {
            put("hourly", it)
            put("timezone", response.getString("timezone"))
            put("utc_offset_seconds", response.getInt("utc_offset_seconds"))
        }
    }

private fun parseHourlyForecast(json: JSONObject): List<HourlyWeather> {
    val times = json.getJSONArray("time")
    val temperatures = json.getJSONArray("temperature_2m")
    val codes = json.getJSONArray("weather_code")
    val daylight = json.getJSONArray("is_day")
    val probabilities = json.getJSONArray("precipitation_probability")
    if (listOf(temperatures, codes, daylight, probabilities).any { it.length() != times.length() }) {
        throw JSONException("Mismatched hourly forecast data")
    }
    var previous: Instant? = null
    return (0 until times.length()).map { index ->
        val time = try {
            Instant.ofEpochSecond(times.getLong(index))
        } catch (exception: DateTimeException) {
            throw JSONException("Invalid hourly forecast time")
        }
        if (previous != null && !time.isAfter(previous)) throw JSONException("Invalid hourly forecast sequence")
        previous = time
        val temperature = if (temperatures.isNull(index)) null else temperatures.getDouble(index)
        if (temperature != null && !temperature.isFinite()) throw JSONException("Invalid hourly temperature")
        val probability = if (probabilities.isNull(index)) null else probabilities.getInt(index)
        if (probability != null && probability !in 0..100) throw JSONException("Invalid precipitation probability")
        val isDay = if (daylight.isNull(index)) null else when (daylight.getInt(index)) {
            0 -> false
            1 -> true
            else -> throw JSONException("Invalid daylight value")
        }
        HourlyWeather(
            time = time,
            temperatureCelsius = temperature,
            weatherCode = if (codes.isNull(index)) null else codes.getInt(index),
            isDay = isDay,
            precipitationProbability = probability
        )
    }
}

internal fun parseWeatherForecast(json: JSONObject, updatedAt: Long): WeatherForecast {
    val current = json.getJSONObject("current")
    val daily = json.getJSONObject("daily")
    val dates = daily.getJSONArray("time")
    val codes = daily.getJSONArray("weather_code")
    val maxima = daily.getJSONArray("temperature_2m_max")
    val minima = daily.getJSONArray("temperature_2m_min")
    if (codes.length() != dates.length() || maxima.length() != dates.length() ||
        minima.length() != dates.length()
    ) {
        throw JSONException("Mismatched daily forecast data")
    }
    val temperature = current.getDouble("temperature_2m")
    if (!temperature.isFinite()) throw JSONException("Invalid current temperature")
    val hourlyJson = json.optJSONObject("hourly")
    val zone = if (hourlyJson == null) ZoneId.of("UTC") else try {
        ZoneId.of(json.getString("timezone"))
    } catch (exception: DateTimeException) {
        throw JSONException("Invalid forecast timezone")
    }
    val utcOffset = if (hourlyJson == null) 0 else json.getInt("utc_offset_seconds")
    if (utcOffset !in -64_800..64_800) throw JSONException("Invalid forecast UTC offset")
    return WeatherForecast(
        temperatureCelsius = temperature,
        weatherCode = current.getInt("weather_code"),
        isDay = current.getInt("is_day") == 1,
        daily = (1 until dates.length().coerceAtMost(8)).mapNotNull { index ->
            if (dates.isNull(index) || codes.isNull(index) ||
                maxima.isNull(index) || minima.isNull(index)
            ) {
                return@mapNotNull null
            }
            val maximum = maxima.getDouble(index)
            val minimum = minima.getDouble(index)
            if (!maximum.isFinite() || !minimum.isFinite()) {
                throw JSONException("Invalid daily temperature")
            }
            val date = try {
                if (dates.get(index) is Number) {
                    Instant.ofEpochSecond(dates.getLong(index))
                        .plusSeconds(utcOffset.toLong())
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()
                } else {
                    LocalDate.parse(dates.getString(index))
                }
            } catch (exception: DateTimeException) {
                throw JSONException("Invalid forecast date")
            }
            DailyWeather(
                date = date,
                weatherCode = codes.getInt(index),
                maximumCelsius = maximum,
                minimumCelsius = minimum
            )
        },
        updatedAtMillis = updatedAt,
        hourly = hourlyJson?.let(::parseHourlyForecast) ?: emptyList(),
        timezone = zone
    )
}

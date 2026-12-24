package com.ogtshadow.voidwisplauncher.weather

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private val Context.weatherDataStore by preferencesDataStore(name = "weather")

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

data class WeatherForecast(
    val temperatureCelsius: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val daily: List<DailyWeather>,
    val updatedAtMillis: Long
)

data class StoredWeather(
    val locations: List<WeatherLocation>,
    val cachedForecasts: Map<String, WeatherForecast>
)

internal class WeatherRepository(context: Context) {
    private val dataStore = context.applicationContext.weatherDataStore

    suspend fun load(): StoredWeather {
        val preferences = dataStore.data.first()
        val locations = JSONArray(preferences[LOCATIONS] ?: "[]")
        val forecasts = JSONObject(preferences[FORECASTS] ?: "{}")
        return StoredWeather(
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
                    val entry = forecasts.getJSONObject(id)
                    put(id, parseWeatherForecast(entry.getJSONObject("forecast"), entry.getLong("updatedAt")))
                }
            }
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
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=8"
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
            dataStore.edit { preferences ->
                val locations = JSONArray(preferences[LOCATIONS] ?: "[]")
                if ((0 until locations.length()).any {
                        locations.getJSONObject(it).getString("id") == location.id
                    }
                ) {
                    val forecasts = JSONObject(preferences[FORECASTS] ?: "{}")
                    forecasts.put(
                        location.id,
                        JSONObject().put("forecast", response).put("updatedAt", updatedAt)
                    )
                    preferences[FORECASTS] = forecasts.toString()
                }
            }
        }
        return forecast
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
                LocalDate.parse(dates.getString(index))
            } catch (exception: DateTimeParseException) {
                throw JSONException("Invalid forecast date")
            }
            DailyWeather(
                date = date,
                weatherCode = codes.getInt(index),
                maximumCelsius = maximum,
                minimumCelsius = minimum
            )
        },
        updatedAtMillis = updatedAt
    )
}

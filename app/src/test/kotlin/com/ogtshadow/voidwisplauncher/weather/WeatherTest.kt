package com.ogtshadow.voidwisplauncher.weather

import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherTest {
    private val first = WeatherLocation("1", "Pierwsza", 52.0, 21.0)
    private val second = WeatherLocation("2", "Druga", 53.0, 22.0)
    private val forecast = WeatherForecast(3.0, 0, true, emptyList(), 123L)

    @Test
    fun unavailableLocationUsesFirstFavorite() = runBlocking {
        val requested = mutableListOf<WeatherLocation>()
        val result = fallbackWeather(listOf(first, second)) {
            requested.add(it)
            forecast
        }
        assertEquals(WeatherResult.Available(first.name, forecast, cached = false), result)
        assertEquals(listOf(first), requested)
    }

    @Test
    fun unavailableLocationWithoutFavoritesShowsLocationError() = runBlocking {
        val result = fallbackWeather(emptyList()) {
            throw AssertionError("Forecast should not be requested")
        }
        assertEquals(WeatherResult.Error(WeatherError.LOCATION_UNAVAILABLE), result)
    }

    @Test(expected = java.io.IOException::class)
    fun unavailableLocationDoesNotHideForecastFailure() {
        runBlocking {
            fallbackWeather(listOf(first)) { throw java.io.IOException("Unavailable") }
        }
    }

    @Test
    fun locationUsesAvailableProviderAndCancelsSlowerRequest() = runBlocking {
        val cancelled = CompletableDeferred<Unit>()
        val result = firstAvailableLocation(listOf("network", "fused")) { provider ->
            if (provider == "network") {
                try {
                    awaitCancellation()
                } finally {
                    cancelled.complete(Unit)
                }
            } else "location"
        }
        assertEquals("location", result)
        assertTrue(cancelled.isCompleted)
    }

    @Test
    fun locationUsesOtherProviderWhenOneReturnsNull() = runBlocking {
        val result = firstAvailableLocation(listOf("network", "fused")) { provider ->
            if (provider == "network") null else "location"
        }
        assertEquals("location", result)
    }

    @Test
    fun locationReturnsNullWhenNoProviderSucceeds() = runBlocking {
        val result = firstAvailableLocation<String>(listOf("network", "fused")) { null }
        assertEquals(null, result)
    }

    @Test
    fun locationTimesOutWithoutWaitingForEachProviderSeparately() = runBlocking {
        val result = firstAvailableLocation<String>(listOf("network", "fused"), 50) {
            delay(10_000)
            "location"
        }
        assertEquals(null, result)
    }

    @Test
    fun recentLocationRejectsOldAndFutureFixes() {
        val minute = 60 * 1_000_000_000L
        val now = 10 * minute
        assertTrue(isRecentLocation(now - 5 * minute, now))
        assertEquals(false, isRecentLocation(now - 5 * minute - 1, now))
        assertEquals(false, isRecentLocation(now + 1, now))
        assertEquals(false, isRecentLocation(0, now))
    }

    @Test
    fun currentForecastIsRestoredAndMarkedAsCached() {
        val stored = StoredWeather(
            emptyList(),
            mapOf(CURRENT_LOCATION_ID to forecast),
            currentLocationName = "Miejscowość",
            locationNameEnabled = true
        )
        assertEquals(
            WeatherResult.Available("Miejscowość", forecast, cached = true),
            cachedCurrentWeather(stored)
        )
        assertEquals(
            WeatherResult.Available(null, forecast, cached = true),
            cachedCurrentWeather(stored.copy(locationNameEnabled = false))
        )
        assertEquals(null, cachedCurrentWeather(StoredWeather(emptyList(), emptyMap())))
    }

    @Test
    fun cachedForecastDoesNotStoreCoordinatesFromServiceResponse() {
        val source = response(3).put("latitude", 52.0).put("longitude", 21.0)
        val cached = forecastForCache(source)
        assertEquals(false, cached.has("latitude"))
        assertEquals(false, cached.has("longitude"))
        assertEquals(parseWeatherForecast(source, 123L), parseWeatherForecast(cached, 123L))
    }

    @Test
    fun failedRefreshKeepsCachedDataAndReportsFailure() {
        val previous = WeatherResult.Available("Miejscowość", forecast, cached = false)
        assertEquals(
            previous.copy(cached = true, refreshError = WeatherError.SERVICE_UNAVAILABLE),
            weatherWithRefreshError(previous, WeatherError.SERVICE_UNAVAILABLE)
        )
        assertEquals(
            WeatherResult.Error(WeatherError.SERVICE_UNAVAILABLE),
            weatherWithRefreshError(null, WeatherError.SERVICE_UNAVAILABLE)
        )
        assertEquals(
            previous.copy(cached = true, refreshError = WeatherError.STORAGE_ERROR),
            weatherWithRefreshError(previous, WeatherError.STORAGE_ERROR)
        )
    }

    @Test
    fun offlineWithoutFavoritesShows404State() {
        assertEquals(
            WeatherResult.Error(WeatherError.NO_FAVORITES),
            offlineWeather(StoredWeather(emptyList(), emptyMap()))
        )
    }

    @Test
    fun offlineUsesFirstFavoriteAndMarksItsForecastCached() {
        assertEquals(
            WeatherResult.Available(first.name, forecast, cached = true),
            offlineWeather(StoredWeather(listOf(first, second), mapOf(first.id to forecast)))
        )
    }

    @Test
    fun offlineDoesNotSubstituteAnotherFavoritesForecast() {
        assertEquals(
            WeatherResult.Error(WeatherError.OFFLINE_NO_CACHE),
            offlineWeather(StoredWeather(listOf(first, second), mapOf(second.id to forecast)))
        )
    }

    @Test
    fun forecastIncludesUpToSevenDaysAfterToday() {
        val result = parseWeatherForecast(response(9), 123L)
        assertEquals(7, result.daily.size)
        assertEquals(LocalDate.parse("2026-12-24"), result.daily.first().date)
        assertEquals(LocalDate.parse("2026-12-30"), result.daily.last().date)
        assertEquals(12.5, result.temperatureCelsius, 0.0)
        assertTrue(result.isDay)
    }

    @Test
    fun forecastAllowsFewerDays() {
        assertEquals(2, parseWeatherForecast(response(3), 123L).daily.size)
    }

    @Test
    fun forecastSkipsUnavailableDays() {
        val response = response(4)
        response.getJSONObject("daily").getJSONArray("temperature_2m_max").put(2, JSONObject.NULL)
        val result = parseWeatherForecast(response, 123L)
        assertEquals(
            listOf(LocalDate.parse("2026-12-24"), LocalDate.parse("2026-12-26")),
            result.daily.map { it.date }
        )
    }

    @Test(expected = JSONException::class)
    fun forecastRejectsMismatchedDailyArrays() {
        val response = response(3)
        response.getJSONObject("daily").put("weather_code", org.json.JSONArray().put(0))
        parseWeatherForecast(response, 123L)
    }

    @Test(expected = JSONException::class)
    fun forecastRejectsInvalidDates() {
        val response = response(3)
        response.getJSONObject("daily").getJSONArray("time").put(1, "invalid")
        parseWeatherForecast(response, 123L)
    }

    private fun response(days: Int): JSONObject {
        val dates = org.json.JSONArray()
        val codes = org.json.JSONArray()
        val maxima = org.json.JSONArray()
        val minima = org.json.JSONArray()
        repeat(days) {
            dates.put(LocalDate.parse("2026-12-23").plusDays(it.toLong()).toString())
            codes.put(0)
            maxima.put(10.0)
            minima.put(1.0)
        }
        return JSONObject()
            .put("current", JSONObject().put("temperature_2m", 12.5).put("weather_code", 0).put("is_day", 1))
            .put(
                "daily",
                JSONObject()
                    .put("time", dates)
                    .put("weather_code", codes)
                    .put("temperature_2m_max", maxima)
                    .put("temperature_2m_min", minima)
            )
    }
}

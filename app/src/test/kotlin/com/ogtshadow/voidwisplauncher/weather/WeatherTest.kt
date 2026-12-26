package com.ogtshadow.voidwisplauncher.weather

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Instant
import java.time.ZoneId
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
    private val now = Instant.parse("2026-12-26T12:00:00Z")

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
            cachedCurrentWeather(stored, now)
        )
        assertEquals(
            WeatherResult.Available(null, forecast, cached = true),
            cachedCurrentWeather(stored.copy(locationNameEnabled = false), now)
        )
        assertEquals(null, cachedCurrentWeather(StoredWeather(emptyList(), emptyMap()), now))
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
    fun unreadableStoredForecastIsSkipped() {
        val stored = JSONObject().put("forecast", forecastForCache(response(3))).put("updatedAt", 123L)

        assertEquals(parseWeatherForecast(response(3), 123L), parseStoredForecast(stored))
        assertEquals(null, parseStoredForecast(JSONObject().put("updatedAt", 123L)))
        assertEquals(null, parseStoredForecast(null))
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
            offlineWeather(StoredWeather(emptyList(), emptyMap()), now)
        )
    }

    @Test
    fun offlineUsesFirstFavoriteAndMarksItsForecastCached() {
        assertEquals(
            WeatherResult.Available(first.name, forecast, cached = true),
            offlineWeather(StoredWeather(listOf(first, second), mapOf(first.id to forecast)), now)
        )
    }

    @Test
    fun offlineDoesNotSubstituteAnotherFavoritesForecast() {
        assertEquals(
            WeatherResult.Error(WeatherError.OFFLINE_NO_CACHE),
            offlineWeather(StoredWeather(listOf(first, second), mapOf(second.id to forecast)), now)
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

    @Test
    fun hourlyForecastCreatesTwelveTwoHourAveragesAndSurvivesCache() {
        val source = hourlyResponse().put("latitude", 52.0).put("longitude", 21.0)
        val parsed = parseWeatherForecast(source, 123L)
        val cachedJson = forecastForCache(source)
        assertEquals(false, cachedJson.has("latitude"))
        assertEquals(false, cachedJson.has("longitude"))
        val cached = parseWeatherForecast(cachedJson, 123L)
        assertEquals(parsed, cached)
        val intervals = cached.nextTwoHourIntervals(Instant.parse("2026-12-23T10:30:00Z"))
        assertEquals(12, intervals.size)
        assertEquals(Instant.parse("2026-12-23T10:00:00Z"), intervals.first().start)
        assertEquals(Instant.parse("2026-12-24T10:00:00Z"), intervals.last().end)
        assertEquals(12, intervals.first().temperatureCelsius)
        assertEquals(23, intervals.first().precipitationProbability)
    }

    @Test
    fun precipitationAveragesDayAndNightSeparatelyInForecastTimezone() {
        val parsed = parseWeatherForecast(hourlyResponse(), 123L)
        val date = LocalDate.parse("2026-12-23")
        assertEquals(27, parsed.dailyPrecipitation(date, true))
        assertEquals(19, parsed.dailyPrecipitation(date, false))
        assertEquals(null, parsed.dailyPrecipitation(date.minusDays(1), true))
    }

    @Test
    fun widgetHidesProbabilityAtOrBelowTenPercent() {
        val source = hourlyResponse()
        source.getJSONObject("hourly").getJSONArray("precipitation_probability").put(6, 11)
        val parsed = parseWeatherForecast(source, 123L)
        assertEquals(null, parsed.widgetPrecipitation(Instant.parse("2026-12-23T04:30:00Z")))
        assertEquals(11, parsed.widgetPrecipitation(Instant.parse("2026-12-23T05:30:00Z")))
        assertEquals(null, parsed.currentPrecipitation(Instant.parse("2027-01-01T00:00:00Z")))
    }

    @Test
    fun missingHourDoesNotMergeNonAdjacentHours() {
        val source = hourlyResponse()
        val hourly = source.getJSONObject("hourly")
        listOf("time", "temperature_2m", "weather_code", "is_day", "precipitation_probability")
            .forEach { hourly.getJSONArray(it).remove(12) }
        val intervals = parseWeatherForecast(source, 123L)
            .nextTwoHourIntervals(Instant.parse("2026-12-23T10:30:00Z"))
        assertEquals(11, intervals.size)
        assertEquals(Instant.parse("2026-12-23T12:00:00Z"), intervals.first().start)
    }

    @Test
    fun missingHourlyValuesAreNotInvented() {
        val response = hourlyResponse()
        val hourly = response.getJSONObject("hourly")
        hourly.getJSONArray("temperature_2m").put(12, JSONObject.NULL)
        hourly.getJSONArray("precipitation_probability").put(12, JSONObject.NULL)
        val parsed = parseWeatherForecast(response, 123L)
        val first = parsed.nextTwoHourIntervals(Instant.parse("2026-12-23T10:30:00Z")).first()
        assertEquals(null, first.temperatureCelsius)
        assertEquals(null, first.precipitationProbability)
        assertEquals(27, parsed.dailyPrecipitation(LocalDate.parse("2026-12-23"), true))
        assertTrue(parseWeatherForecast(response(3), 123L).hourly.isEmpty())
    }

    @Test(expected = JSONException::class)
    fun forecastRejectsMismatchedHourlyArrays() {
        val response = hourlyResponse()
        response.getJSONObject("hourly").put("precipitation_probability", org.json.JSONArray())
        parseWeatherForecast(response, 123L)
    }

    @Test
    fun repeatedAutumnHourUsesBothOffsetsInChronologicalOrder() {
        val response = hourlyResponse(
            start = LocalDateTime.parse("2026-10-25T01:00"),
            hours = 4
        )
        val times = parseWeatherForecast(response, 123L).hourly.map { it.time }
        assertEquals(
            listOf(
                Instant.parse("2026-10-24T23:00:00Z"),
                Instant.parse("2026-10-25T00:00:00Z"),
                Instant.parse("2026-10-25T01:00:00Z"),
                Instant.parse("2026-10-25T02:00:00Z")
            ),
            times
        )
    }

    @Test
    fun springTimeChangeKeepsTwentyFourRealHours() {
        val source = hourlyResponse(start = LocalDateTime.parse("2026-03-29T00:00"))
        val parsed = parseWeatherForecast(source, 123L)
        val intervals = parsed.nextTwoHourIntervals(Instant.parse("2026-03-28T23:30:00Z"))
        assertEquals(12, intervals.size)
        assertEquals(0, intervals.first().start.atZone(parsed.timezone).hour)
        assertEquals(3, intervals.first().end.atZone(parsed.timezone).hour)
        assertEquals(24 * 3600, intervals.last().end.epochSecond - intervals.first().start.epochSecond)
    }

    @Test
    fun unixDailyDatesRemainCorrectAcrossDaylightSavingChange() {
        val response = hourlyResponse()
        response.getJSONObject("daily").put(
            "time",
            org.json.JSONArray()
                .put(Instant.parse("2026-10-24T22:00:00Z").epochSecond)
                .put(Instant.parse("2026-10-25T22:00:00Z").epochSecond)
                .put(Instant.parse("2026-10-26T22:00:00Z").epochSecond)
        )
        response.put("utc_offset_seconds", 7200)
        val parsed = parseWeatherForecast(response, 123L)
        assertEquals(
            listOf(LocalDate.parse("2026-10-26"), LocalDate.parse("2026-10-27")),
            parsed.daily.map { it.date }
        )
    }

    private fun hourlyResponse(
        start: LocalDateTime = LocalDateTime.parse("2026-12-23T00:00"),
        hours: Int = 48
    ): JSONObject {
        val times = org.json.JSONArray()
        val temperatures = org.json.JSONArray()
        val codes = org.json.JSONArray()
        val daylight = org.json.JSONArray()
        val probabilities = org.json.JSONArray()
        val zone = ZoneId.of("Europe/Warsaw")
        val startInstant = start.atZone(zone).toInstant()
        repeat(hours) { index ->
            val time = startInstant.plusSeconds(index * 3600L)
            val localTime = time.atZone(zone)
            times.put(time.epochSecond)
            temperatures.put((index % 24).toDouble())
            codes.put(0)
            daylight.put(if (localTime.hour in 8..19) 1 else 0)
            probabilities.put((index % 24) * 2)
        }
        return response(3)
            .put("timezone", zone.id)
            .put("utc_offset_seconds", 3600)
            .put(
                "hourly",
                JSONObject()
                    .put("time", times)
                    .put("temperature_2m", temperatures)
                    .put("weather_code", codes)
                    .put("is_day", daylight)
                    .put("precipitation_probability", probabilities)
            )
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

    @Test
    fun storageErrorsFromDataStoreAndJsonAreHandledAlike() {
        assertEquals("io", handleStorageErrors(onError = { "io" }) { throw java.io.IOException() })
        assertEquals("json", handleStorageErrors(onError = { "json" }) { throw JSONException("bad") })
        assertEquals("value", handleStorageErrors(onError = { "error" }) { "value" })
    }

    @Test(expected = IllegalStateException::class)
    fun otherExceptionsAreNotSwallowedAsStorageErrors() {
        handleStorageErrors(onError = { Unit }) { throw IllegalStateException() }
    }

    @Test
    fun firstFavoriteCachedWeatherUsesOnlyTheFirstFavorite() {
        assertEquals(
            WeatherResult.Available(first.name, forecast, cached = true),
            firstFavoriteCachedWeather(StoredWeather(listOf(first, second), mapOf(first.id to forecast)), now)
        )
        assertEquals(
            null,
            firstFavoriteCachedWeather(StoredWeather(listOf(first, second), mapOf(second.id to forecast)), now)
        )
        assertEquals(null, firstFavoriteCachedWeather(StoredWeather(emptyList(), emptyMap()), now))
    }

    @Test
    fun locationPermissionNoticeKeepsForecastAndMarksMissingPermission() {
        val available = WeatherResult.Available(first.name, forecast, cached = false)

        assertEquals(
            available.copy(refreshError = WeatherError.LOCATION_PERMISSION),
            withLocationPermissionNotice(available)
        )
        assertEquals(
            WeatherResult.Error(WeatherError.LOCATION_UNAVAILABLE),
            withLocationPermissionNotice(WeatherResult.Error(WeatherError.LOCATION_UNAVAILABLE))
        )
    }

    private fun forecastFrom(hoursAgo: Long) =
        forecast.copy(updatedAtMillis = now.minusSeconds(hoursAgo * 3600).toEpochMilli())

    private fun storedWithCurrent(hoursAgo: Long, locations: List<WeatherLocation> = listOf(first)) =
        StoredWeather(
            locations = locations,
            cachedForecasts = mapOf(
                CURRENT_LOCATION_ID to forecastFrom(hoursAgo),
                first.id to forecast
            )
        )

    private fun withoutLocation(stored: StoredWeather, onCached: (WeatherResult.Available) -> Unit = {}) =
        runBlocking {
            weatherWithoutLocation(stored, now, WeatherError.LOCATION_UNAVAILABLE, onCached) { forecast }
        }

    @Test
    fun recentCurrentForecastIsKeptInsteadOfTheFirstFavorite() {
        val stored = storedWithCurrent(hoursAgo = 12)

        assertEquals(
            WeatherResult.Available(
                null,
                forecastFrom(hoursAgo = 12),
                cached = true,
                refreshError = WeatherError.LOCATION_UNAVAILABLE
            ),
            withoutLocation(stored, onCached = { throw AssertionError("Favorite should not be shown") })
        )
        assertEquals(
            WeatherResult.Available(null, forecastFrom(hoursAgo = 12), cached = true),
            offlineWeather(stored, now)
        )
    }

    @Test
    fun oldCurrentForecastGivesWayToTheFirstFavorite() {
        val stored = storedWithCurrent(hoursAgo = 13)
        val shown = mutableListOf<WeatherResult.Available>()

        assertEquals(
            WeatherResult.Available(first.name, forecast, cached = false),
            withoutLocation(stored, onCached = shown::add)
        )
        assertEquals(listOf(WeatherResult.Available(first.name, forecast, cached = true)), shown)
        assertEquals(
            WeatherResult.Available(first.name, forecast, cached = true),
            offlineWeather(stored, now)
        )
    }

    @Test
    fun oldCurrentForecastIsStillBetterThanAnError() {
        val stored = storedWithCurrent(hoursAgo = 30, locations = emptyList())
        val old = WeatherResult.Available(null, forecastFrom(hoursAgo = 30), cached = true)

        assertEquals(old, offlineWeather(stored, now))
        assertEquals(old.copy(refreshError = WeatherError.LOCATION_UNAVAILABLE), withoutLocation(stored))
    }

    @Test
    fun withoutAnyForecastMissingLocationIsReported() {
        assertEquals(
            WeatherResult.Error(WeatherError.LOCATION_UNAVAILABLE),
            withoutLocation(StoredWeather(emptyList(), emptyMap()))
        )
    }

    @Test
    fun savedForecastShowsTheCurrentHourAndOnlyComingDays() {
        val today = LocalDate.of(2026, 12, 26)
        val saved = forecastFrom(hoursAgo = 5).copy(
            daily = listOf(today, today.plusDays(1)).map { DailyWeather(it, 0, 5.0, 1.0) },
            hourly = listOf(
                HourlyWeather(now.minusSeconds(3600), 4.0, 1, true, 0),
                HourlyWeather(now, 7.5, 61, false, 80)
            )
        )

        val shown = saved.asOf(now.plusSeconds(600))

        assertEquals(7.5, shown.temperatureCelsius, 0.0)
        assertEquals(61, shown.weatherCode)
        assertEquals(false, shown.isDay)
        assertEquals(listOf(today.plusDays(1)), shown.daily.map(DailyWeather::date))
        assertEquals(saved.updatedAtMillis, shown.updatedAtMillis)
    }

    @Test
    fun returningHomeRefreshesOnlyOldOrUncertainWeather() {
        val justFetched = WeatherResult.Available(null, forecastFrom(hoursAgo = 0), cached = false)
        fun needsRefresh(shown: WeatherResult, permission: Boolean = true, minutesLater: Long = 9) =
            needsWeatherRefresh(shown, permission, now.plusSeconds(minutesLater * 60))

        assertEquals(false, needsRefresh(justFetched))
        assertEquals(true, needsRefresh(justFetched, minutesLater = 10))
        assertEquals("cofnięty zegar", true, needsRefresh(justFetched, minutesLater = -1))
        assertEquals(true, needsRefresh(justFetched.copy(cached = true)))
        assertEquals(true, needsRefresh(justFetched.copy(refreshError = WeatherError.LOCATION_UNAVAILABLE)))
        assertEquals(true, needsRefresh(WeatherResult.Loading))

        val withoutPermission = justFetched.copy(refreshError = WeatherError.LOCATION_PERMISSION)
        assertEquals(false, needsRefresh(withoutPermission, permission = false))
        assertEquals(true, needsRefresh(withoutPermission, permission = true))
    }

    @Test
    fun refreshingMarksOnlyOldForecastsAsSaved() {
        val recent = WeatherResult.Available(null, forecastFrom(hoursAgo = 0), cached = false)
        val old = WeatherResult.Available(null, forecastFrom(hoursAgo = 1), cached = false)

        assertEquals(recent, whileRefreshing(recent, now))
        assertEquals(old.copy(cached = true), whileRefreshing(old, now))
        assertEquals(
            WeatherResult.Loading,
            whileRefreshing(WeatherResult.Error(WeatherError.NO_FAVORITES), now)
        )
    }

    @Test
    fun freshForecastIsShownAsReceived() {
        val fresh = forecastFrom(hoursAgo = 0).copy(
            hourly = listOf(HourlyWeather(now, 7.5, 61, false, 80))
        )

        assertEquals(fresh, fresh.asOf(now.plusSeconds(600)))
    }
}

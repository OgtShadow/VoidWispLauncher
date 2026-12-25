package com.ogtshadow.voidwisplauncher.search

import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeZoneQueryTest {
    private val cities = additionalZoneCities + listOf(
        ZoneCity("Tokio", "Asia/Tokyo"),
        ZoneCity("Nowy Jork", "America/New_York"),
        ZoneCity("Londyn", "Europe/London"),
        ZoneCity("Praga", "Europe/Prague"),
        ZoneCity("Paryż", "Europe/Paris"),
        ZoneCity("Wiedeń", "Europe/Vienna"),
        ZoneCity("Ateny", "Europe/Athens")
    )

    private fun cityFor(raw: String): String? =
        cityOfTimeQuery(SearchQuery.of(raw).normalized)?.let { findZoneCity(cities, it)?.name }

    @Test
    fun recognizesDifferentWaysOfAsking() {
        listOf(
            "która godzina w Tokio", "która jest godzina w tokio", "godzina w Tokio",
            "godz tokio", "czas w Tokio", "czas tokio", "która jest teraz godzina w Tokio"
        ).forEach { assertEquals(it, "Tokio", cityFor(it)) }
    }

    @Test
    fun acceptsInflectedNames() {
        assertEquals("Nowy Jork", cityFor("godzina w Nowym Jorku"))
        assertEquals("Praga", cityFor("godzina w Pradze"))
        assertEquals("Paryż", cityFor("godzina w Paryżu"))
        assertEquals("Wiedeń", cityFor("godzina w Wiedniu"))
        assertEquals("Ateny", cityFor("godzina w Atenach"))
        assertEquals("Londyn", cityFor("czas w Londynie"))
        assertEquals("San Francisco", cityFor("godzina w San Francisco"))
        assertEquals("Kraków", cityFor("godzina w Krakowie"))
    }

    @Test
    fun otherQueriesAreNotCities() {
        listOf("zegar", "czas", "godzina", "czas pracy", "która godzina", "tokio", "czas na film")
            .forEach { assertNull(it, cityFor(it)) }
    }

    @Test
    fun timeCarriesTheDayDifference() {
        val evening = Instant.parse("2026-01-10T20:00:00Z")
        val warsaw = ZoneId.of("Europe/Warsaw")

        assertEquals(
            CityTime("Tokio", "05:00", 1),
            cityTimeAt(ZoneCity("Tokio", "Asia/Tokyo"), evening, warsaw)
        )
        assertEquals(
            CityTime("Londyn", "20:00", 0),
            cityTimeAt(ZoneCity("Londyn", "Europe/London"), evening, warsaw)
        )
        assertEquals(
            CityTime("Honolulu", "13:30", -1),
            cityTimeAt(ZoneCity("Honolulu", "Pacific/Honolulu"), Instant.parse("2026-01-10T23:30:00Z"), warsaw)
        )
    }

    @Test
    fun additionalCitiesUseExistingZones() {
        additionalZoneCities.forEach { ZoneId.of(it.zoneId) }
    }

    @Test
    fun providerShowsCityAndDay() = runBlocking {
        val provider = AnswerSearchProvider(
            cities = { cities },
            dayLabel = { if (it > 0) "jutro" else null },
            now = { Instant.parse("2026-01-10T20:00:00Z") },
            homeZone = { ZoneId.of("Europe/Warsaw") }
        )

        val result = provider.search(SearchQuery.of("godzina w Tokio")).single()

        assertEquals("05:00", result.title)
        assertEquals("Tokio, jutro", result.subtitle)
        assertEquals(SearchResultPayload.Answer("05:00"), result.payload)
    }
}

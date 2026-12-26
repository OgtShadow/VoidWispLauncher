package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.calendar.CalendarEvent
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarSearchProviderTest {
    /** Sobota. */
    private val today = LocalDate.of(2026, 12, 26)
    private val warsaw = ZoneId.of("Europe/Warsaw")
    private var events = emptyList<CalendarEvent>()
    private val provider = CalendarSearchProvider(
        texts = CalendarSearchTexts(
            today = "dziś",
            tomorrow = "jutro",
            dayAfterTomorrow = "pojutrze",
            openDay = { "Otwórz kalendarz: $it" },
            untitledEvent = "Bez tytułu",
            allDay = "Cały dzień",
            from = { "od $it" },
            until = { "do $it" }
        ),
        eventsSource = { events },
        clock = { Clock.fixed(Instant.ofEpochMilli(millis(today, LocalTime.NOON)), warsaw) }
    )

    private fun millis(day: LocalDate, time: LocalTime) =
        day.atTime(time).atZone(warsaw).toInstant().toEpochMilli()

    private fun event(id: Long, day: LocalDate, title: String?, location: String? = null) =
        CalendarEvent.of(
            id = id,
            title = title,
            location = location,
            beginMillis = millis(day, LocalTime.of(10, 30)),
            endMillis = millis(day, LocalTime.of(11, 0)),
            allDay = false
        )

    private fun search(text: String) = runBlocking { provider.search(SearchQuery.of(text)) }

    @Test
    fun dayQueryOpensCalendarOnThatDay() {
        val result = search("jutro").single()

        assertEquals("Otwórz kalendarz: jutro", result.title)
        assertEquals(SearchResultPayload.CalendarDay(today.plusDays(1)), result.payload)
    }

    @Test
    fun eventsOfTheDayStandBeforeTheCalendarRow() {
        val tomorrow = today.plusDays(1)
        events = listOf(
            event(1, tomorrow, "Dentysta", "Sala 2"),
            event(2, tomorrow, null),
            event(3, today.plusDays(2), "Później")
        )

        val results = search("jutro")

        assertEquals(listOf("Dentysta", "Bez tytułu", "Otwórz kalendarz: jutro"), results.map { it.title })
        assertEquals(listOf("10:30–11:00, Sala 2", "10:30–11:00", null), results.map { it.subtitle })
        assertEquals(
            SearchResultPayload.CalendarEvent(
                id = 1,
                beginMillis = millis(tomorrow, LocalTime.of(10, 30)),
                endMillis = millis(tomorrow, LocalTime.of(11, 0))
            ),
            results.first().payload
        )
    }

    @Test
    fun titleSearchShowsTheDate() {
        events = listOf(event(1, LocalDate.of(2027, 1, 6), "Dentysta", "Sala 2"))

        val result = search("dent").single()

        assertEquals("Dentysta", result.title)
        assertEquals("śr. 6 sty, 10:30–11:00", result.subtitle)
    }

    @Test
    fun weekdayShowsItsDate() {
        assertEquals("Otwórz kalendarz: piątek, 1 sty", search("piątek").single().title)
    }

    @Test
    fun otherTextHasNoCalendarRow() {
        assertTrue(search("gmail").isEmpty())
    }
}

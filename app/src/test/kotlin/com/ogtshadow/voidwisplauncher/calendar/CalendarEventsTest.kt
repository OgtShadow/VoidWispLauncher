package com.ogtshadow.voidwisplauncher.calendar

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarEventsTest {
    private val warsaw = ZoneId.of("Europe/Warsaw")
    private val today = LocalDate.of(2026, 12, 26)
    private val noon = today.atTime(12, 0).atZone(warsaw).toInstant()

    private fun timed(id: Long, begin: LocalDateTime, end: LocalDateTime) = CalendarEvent.of(
        id = id,
        title = "Wydarzenie $id",
        location = null,
        beginMillis = begin.atZone(warsaw).toInstant().toEpochMilli(),
        endMillis = end.atZone(warsaw).toInstant().toEpochMilli(),
        allDay = false
    )

    /** Tak zapisuje je system: od północy do północy w UTC, koniec wyłącznie. */
    private fun allDay(id: Long, first: LocalDate, days: Long = 1) = CalendarEvent.of(
        id = id,
        title = "Święto",
        location = null,
        beginMillis = first.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        endMillis = first.plusDays(days).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        allDay = true
    )

    private fun idsOn(day: LocalDate, vararg events: CalendarEvent, zone: ZoneId = warsaw) =
        calendarEventsOn(events.toList(), day, noon, zone).map(CalendarEvent::id)

    @Test
    fun todaySkipsEndedEventsAndStartsWithTheNearest() {
        assertEquals(
            listOf(2L, 3L),
            idsOn(
                today,
                timed(3, today.atTime(18, 0), today.atTime(19, 0)),
                timed(1, today.atTime(9, 0), today.atTime(10, 0)),
                timed(2, today.atTime(11, 30), today.atTime(12, 30))
            )
        )
    }

    @Test
    fun allDayEventsComeAfterTimedOnesWithinTheLimit() {
        assertEquals(
            listOf(1L, 2L, 3L),
            idsOn(
                today.plusDays(1),
                allDay(3, today.plusDays(1)),
                allDay(4, today.plusDays(1)),
                timed(2, today.plusDays(1).atTime(15, 0), today.plusDays(1).atTime(16, 0)),
                timed(1, today.plusDays(1).atTime(8, 0), today.plusDays(1).atTime(9, 0))
            )
        )
    }

    @Test
    fun allDayEventStaysOnItsDateInEveryZone() {
        val event = allDay(1, today)
        listOf("Europe/Warsaw", "America/Los_Angeles", "Pacific/Auckland").map(ZoneId::of).forEach { zone ->
            assertEquals(today, event.firstDay(zone))
            assertEquals(today, event.lastDay(zone))
        }
        assertEquals(emptyList<Long>(), idsOn(today.plusDays(1), event))
        assertFalse(event.hasEnded(noon, warsaw))
        assertTrue(event.hasEnded(noon.plusSeconds(24 * 3600), warsaw))
    }

    @Test
    fun multiDayEventIsVisibleOnEachOfItsDays() {
        val trip = timed(1, today.atTime(20, 0), today.plusDays(2).atTime(10, 0))

        assertEquals(EventTime.From("20:00"), eventTimeOn(trip, today, warsaw))
        assertEquals(EventTime.AllDay, eventTimeOn(trip, today.plusDays(1), warsaw))
        assertEquals(EventTime.Until("10:00"), eventTimeOn(trip, today.plusDays(2), warsaw))
        assertEquals(listOf(1L), idsOn(today.plusDays(1), trip))
        assertEquals(emptyList<Long>(), idsOn(today.plusDays(3), trip))
    }

    @Test
    fun eventEndingAtMidnightDoesNotReachTheNextDay() {
        val evening = timed(1, today.atTime(22, 0), today.plusDays(1).atTime(0, 0))

        assertEquals(EventTime.Hours("22:00–00:00"), eventTimeOn(evening, today, warsaw))
        assertEquals(emptyList<Long>(), idsOn(today.plusDays(1), evening))
    }

    @Test
    fun eventWithoutDurationShowsOneHour() {
        val reminder = timed(1, today.atTime(13, 0), today.atTime(13, 0))

        assertEquals(listOf(1L), idsOn(today, reminder))
        assertEquals(EventTime.Hours("13:00"), eventTimeOn(reminder, today, warsaw))
    }

    @Test
    fun titleSearchTakesTheNearestOccurrenceOfASeries() {
        val events = listOf(
            timed(7, today.plusDays(9).atTime(9, 0), today.plusDays(9).atTime(10, 0)),
            timed(7, today.atTime(9, 0), today.atTime(10, 0)),
            timed(7, today.plusDays(2).atTime(9, 0), today.plusDays(2).atTime(10, 0)),
            timed(8, today.plusDays(1).atTime(9, 0), today.plusDays(1).atTime(10, 0)),
            allDay(9, today.plusDays(1))
        )

        val found = filterCalendarEvents(events, "wydarzenie", noon, warsaw)

        assertEquals(listOf(8L, 7L), found.map(CalendarEvent::id))
        assertEquals(today.plusDays(2), found.last().firstDay(warsaw))
        assertEquals(listOf(9L), filterCalendarEvents(events, "swi", noon, warsaw).map(CalendarEvent::id))
    }

    @Test
    fun titleSearchNeedsThreeLettersFromTheStartOfAWord() {
        val events = listOf(allDay(1, today))

        assertEquals(emptyList<CalendarEvent>(), filterCalendarEvents(events, "sw", noon, warsaw))
        assertEquals(emptyList<CalendarEvent>(), filterCalendarEvents(events, "eto", noon, warsaw))
    }

    @Test
    fun blankTitleAndLocationAreMissing() {
        val event = CalendarEvent.of(1, " ", "", 0, 0, allDay = false)

        assertNull(event.title)
        assertNull(event.location)
    }
}

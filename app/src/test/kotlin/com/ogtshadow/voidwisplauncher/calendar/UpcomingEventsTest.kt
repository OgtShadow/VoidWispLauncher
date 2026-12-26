package com.ogtshadow.voidwisplauncher.calendar

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class UpcomingEventsTest {
    private val warsaw = ZoneId.of("Europe/Warsaw")
    private val today = LocalDate.of(2026, 12, 31)
    private val noon = today.atTime(12, 0).atZone(warsaw).toInstant()

    private fun timed(id: Long, begin: LocalDateTime, end: LocalDateTime = begin.plusHours(1)) =
        CalendarEvent.of(
            id = id,
            title = "Wydarzenie $id",
            location = null,
            beginMillis = begin.atZone(warsaw).toInstant().toEpochMilli(),
            endMillis = end.atZone(warsaw).toInstant().toEpochMilli(),
            allDay = false
        )

    private fun allDay(id: Long, first: LocalDate, days: Long = 1) = CalendarEvent.of(
        id = id,
        title = "Święto",
        location = null,
        beginMillis = first.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        endMillis = first.plusDays(days).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        allDay = true
    )

    private fun shown(vararg events: CalendarEvent, zone: ZoneId = warsaw) =
        upcomingEvents(events.toList(), noon, zone).map { it.event.id to it.dateText }

    @Test
    fun sortsByDayWithAllDayEventsLastAcrossTheYear() {
        assertEquals(
            listOf(1L to "31/12 18:00", 2L to "31/12", 3L to "01/01 09:05", 4L to "01/01"),
            shown(
                allDay(4, today.plusDays(1)),
                timed(3, today.plusDays(1).atTime(9, 5)),
                allDay(2, today),
                timed(1, today.atTime(18, 0))
            )
        )
    }

    @Test
    fun endedEventsDisappearAndRunningOnesStay() {
        assertEquals(
            listOf(2L to "31/12 11:30"),
            shown(
                timed(1, today.atTime(10, 0)),
                timed(2, today.atTime(11, 30)),
                allDay(3, today.minusDays(1))
            )
        )
    }

    @Test
    fun eventsStartedEarlierShowTodayWithoutTime() {
        assertEquals(
            listOf(1L to "31/12", 2L to "31/12"),
            shown(
                allDay(2, today.minusDays(2), days = 5),
                timed(1, today.minusDays(1).atTime(20, 0), today.atTime(14, 0))
            )
        )
    }

    @Test
    fun allDayEventKeepsItsDateInEveryZone() {
        listOf("America/Los_Angeles", "Pacific/Auckland").map(ZoneId::of).forEach { zone ->
            assertEquals(
                listOf(1L to "02/01"),
                shown(allDay(1, LocalDate.of(2027, 1, 2)), zone = zone)
            )
        }
    }

    @Test
    fun showsAtMostSevenNearest() {
        val events = (1L..10L).map { timed(it, today.plusDays(it).atTime(8, 0)) }.reversed()
        assertEquals((1L..7L).toList(), shown(*events.toTypedArray()).map { it.first })
    }
}

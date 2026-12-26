package com.ogtshadow.voidwisplauncher.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Ile wydarzeń najwyżej pokazuje panel pod zegarem (docs/done/HOME_EVENTS_PLAN.md, `J1`). */
const val UPCOMING_EVENT_LIMIT = 7

private val dayFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val dayTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm")

/** Wydarzenie z gotową datą do panelu: `26/12 11:30` albo samo `26/12`. */
data class UpcomingEvent(val event: CalendarEvent, val dateText: String)

/**
 * Najbliższe niezakończone wydarzenia. Dzień po dniu, a w danym dniu całodniowe po tych z godziną.
 * Trwające od wcześniejszego dnia liczą się jako dzisiejsze, żeby na górze nie stała stara data.
 */
fun upcomingEvents(
    events: List<CalendarEvent>,
    now: Instant,
    zone: ZoneId,
    limit: Int = UPCOMING_EVENT_LIMIT
): List<UpcomingEvent> {
    val today = now.atZone(zone).toLocalDate()
    fun shownDay(event: CalendarEvent): LocalDate = maxOf(event.firstDay(zone), today)
    return events
        .filterNot { it.hasEnded(now, zone) }
        .sortedWith(
            compareBy(::shownDay, CalendarEvent::allDay, CalendarEvent::begin, CalendarEvent::id)
        )
        .take(limit)
        .map { event ->
            val hasTime = !event.allDay && event.firstDay(zone) >= today
            UpcomingEvent(
                event = event,
                dateText = if (hasTime) {
                    dayTimeFormatter.format(event.begin.atZone(zone))
                } else {
                    dayFormatter.format(shownDay(event))
                }
            )
        }
}

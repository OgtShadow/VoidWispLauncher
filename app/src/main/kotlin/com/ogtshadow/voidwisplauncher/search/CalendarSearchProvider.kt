package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.calendar.CalendarEvent
import com.ogtshadow.voidwisplauncher.calendar.EventTime
import com.ogtshadow.voidwisplauncher.calendar.calendarDayOf
import com.ogtshadow.voidwisplauncher.calendar.calendarEventsOn
import com.ogtshadow.voidwisplauncher.calendar.eventTimeOn
import com.ogtshadow.voidwisplauncher.calendar.filterCalendarEvents
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val polish = Locale.forLanguageTag("pl-PL")
private val dayFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM", polish)
private val shortDayFormatter = DateTimeFormatter.ofPattern("EEE d MMM", polish)

/** Teksty wierszy sekcji Kalendarz; z zewnątrz, żeby dostawca dał się testować na JVM. */
data class CalendarSearchTexts(
    val today: String,
    val tomorrow: String,
    val dayAfterTomorrow: String,
    val openDay: (day: String) -> String,
    val untitledEvent: String,
    val allDay: String,
    val from: (time: String) -> String,
    val until: (time: String) -> String
)

/**
 * Dostawca sekcji Kalendarz (Etap 15). Czyta z pamięci, więc nie włącza wygaszania.
 *
 * Wiersz „Otwórz kalendarz: jutro" (`T3`) nie wymaga zgody — tylko otwiera aplikację kalendarza.
 *
 * @param eventsSource wydarzenia w pamięci; pusta lista, gdy źródło jest wyłączone albo brak zgody.
 */
class CalendarSearchProvider(
    private val texts: CalendarSearchTexts,
    private val eventsSource: () -> List<CalendarEvent> = { emptyList() },
    private val clock: () -> Clock = Clock::systemDefaultZone
) : SearchProvider {
    override val section = SearchSection.CALENDAR

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        val clock = clock()
        val today = LocalDate.now(clock)
        val now = clock.instant()
        val day = calendarDayOf(query.normalized, today)
            ?: return filterCalendarEvents(eventsSource(), query.normalized, now, clock.zone)
                .map { eventResult(it, datedEventSubtitle(it, today, clock.zone)) }
        return calendarEventsOn(eventsSource(), day, now, clock.zone)
            .map { eventResult(it, dayEventSubtitle(it, day, clock.zone)) } + openDayResult(day, today)
    }

    private fun dayEventSubtitle(event: CalendarEvent, day: LocalDate, zone: ZoneId): String =
        listOfNotNull(timeText(event, day, zone), event.location).joinToString(", ")

    /** „śr. 7 sty, 10:30–11:00"; trwające od kilku dni pokazuje dzisiaj, nie dawny początek. */
    private fun datedEventSubtitle(event: CalendarEvent, today: LocalDate, zone: ZoneId): String {
        val day = maxOf(event.firstDay(zone), today)
        return "${shortDayFormatter.format(day)}, ${timeText(event, day, zone)}"
    }

    private fun timeText(event: CalendarEvent, day: LocalDate, zone: ZoneId): String =
        when (val time = eventTimeOn(event, day, zone)) {
            EventTime.AllDay -> texts.allDay
            is EventTime.Hours -> time.text
            is EventTime.From -> texts.from(time.time)
            is EventTime.Until -> texts.until(time.time)
        }

    // Powtarzalne wydarzenie ma jeden identyfikator, więc klucz wiersza zawiera też początek.
    private fun eventResult(event: CalendarEvent, subtitle: String) = SearchResult(
        id = "event:${event.id}:${event.begin.toEpochMilli()}",
        title = event.title ?: texts.untitledEvent,
        subtitle = subtitle,
        section = SearchSection.CALENDAR,
        payload = SearchResultPayload.CalendarEvent(
            id = event.id,
            beginMillis = event.begin.toEpochMilli(),
            endMillis = event.end.toEpochMilli()
        )
    )

    private fun openDayResult(day: LocalDate, today: LocalDate) = SearchResult(
        id = "calendar:open",
        title = texts.openDay(
            when (ChronoUnit.DAYS.between(today, day)) {
                0L -> texts.today
                1L -> texts.tomorrow
                2L -> texts.dayAfterTomorrow
                else -> dayFormatter.format(day)
            }
        ),
        subtitle = null,
        section = SearchSection.CALENDAR,
        payload = SearchResultPayload.CalendarDay(day)
    )
}

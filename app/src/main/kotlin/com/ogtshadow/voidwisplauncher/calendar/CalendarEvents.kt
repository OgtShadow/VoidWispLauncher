package com.ogtshadow.voidwisplauncher.calendar

import com.ogtshadow.voidwisplauncher.apps.AppSearchMatch
import com.ogtshadow.voidwisplauncher.apps.appSearchMatch
import com.ogtshadow.voidwisplauncher.apps.normalizeAppSearchText
import com.ogtshadow.voidwisplauncher.apps.searchWords
import com.ogtshadow.voidwisplauncher.search.SECTION_RESULT_LIMIT
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Ile wydarzeń najwyżej trafia do wyników jednego zapytania. */
const val CALENDAR_EVENT_LIMIT = SECTION_RESULT_LIMIT

private const val MIN_TITLE_QUERY_LENGTH = 3

/** Początek tytułu albo słowa; trafienia w środku słowa zasłaniałyby aplikacje przypadkami. */
private val acceptedTitleMatches = setOf(AppSearchMatch.PREFIX, AppSearchMatch.WORD_PREFIX)

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Jedno wystąpienie wydarzenia (powtarzalne mają ich wiele z tym samym [id]). Trzymane wyłącznie
 * w pamięci procesu.
 *
 * Czasy są takie, jak podaje system: przy [allDay] to północe w UTC, więc daty takich wydarzeń
 * trzeba czytać w UTC, a nie w naszej strefie — pilnują tego [firstDay] i [lastDay].
 */
data class CalendarEvent(
    val id: Long,
    val title: String?,
    val normalizedTitle: String,
    val location: String?,
    val begin: Instant,
    val end: Instant,
    val allDay: Boolean
) {
    private val titleWords: List<String> = searchWords(normalizedTitle)

    fun titleMatches(normalizedQuery: String, queryWords: List<String>): Boolean =
        appSearchMatch(normalizedTitle, titleWords, normalizedQuery, queryWords) in acceptedTitleMatches

    fun firstDay(zone: ZoneId): LocalDate = begin.atZone(dateZone(zone)).toLocalDate()

    /** Ostatni dzień włącznie; koniec o północy nie zahacza o następny dzień. */
    fun lastDay(zone: ZoneId): LocalDate {
        val first = firstDay(zone)
        if (end <= begin) return first
        return maxOf(first, end.minusMillis(1).atZone(dateZone(zone)).toLocalDate())
    }

    fun hasEnded(now: Instant, zone: ZoneId): Boolean =
        if (allDay) lastDay(zone) < now.atZone(zone).toLocalDate() else maxOf(begin, end) <= now

    private fun dateZone(zone: ZoneId): ZoneId = if (allDay) ZoneOffset.UTC else zone

    companion object {
        fun of(
            id: Long,
            title: String?,
            location: String?,
            beginMillis: Long,
            endMillis: Long,
            allDay: Boolean
        ): CalendarEvent {
            val shownTitle = title?.trim()?.takeIf(String::isNotEmpty)
            return CalendarEvent(
                id = id,
                title = shownTitle,
                normalizedTitle = normalizeAppSearchText(shownTitle.orEmpty()),
                location = location?.trim()?.takeIf(String::isNotEmpty),
                begin = Instant.ofEpochMilli(beginMillis),
                end = Instant.ofEpochMilli(endMillis),
                allDay = allDay
            )
        }
    }
}

/**
 * Wydarzenia dnia (`T1`): niezakończone, od najbliższego; całodniowe po tych z godziną, żeby święta
 * i urodziny nie wyprzedzały spotkań.
 */
fun calendarEventsOn(
    events: List<CalendarEvent>,
    day: LocalDate,
    now: Instant,
    zone: ZoneId,
    limit: Int = CALENDAR_EVENT_LIMIT
): List<CalendarEvent> = events
    .filter { event -> day in event.firstDay(zone)..event.lastDay(zone) && !event.hasEnded(now, zone) }
    .sortedWith(compareBy(CalendarEvent::allDay, CalendarEvent::begin, CalendarEvent::id))
    .take(limit)

/**
 * Wydarzenia pasujące tytułem (`T4`), od najbliższego. Z serii powtarzalnej tylko najbliższe
 * wystąpienie — inaczej cotygodniowe spotkanie zajęłoby wszystkie miejsca.
 */
fun filterCalendarEvents(
    events: List<CalendarEvent>,
    normalizedQuery: String,
    now: Instant,
    zone: ZoneId,
    limit: Int = CALENDAR_EVENT_LIMIT
): List<CalendarEvent> {
    if (normalizedQuery.length < MIN_TITLE_QUERY_LENGTH) return emptyList()
    val queryWords = searchWords(normalizedQuery)
    return events
        .filter { it.titleMatches(normalizedQuery, queryWords) && !it.hasEnded(now, zone) }
        .sortedWith(compareBy(CalendarEvent::begin, CalendarEvent::id))
        .distinctBy(CalendarEvent::id)
        .take(limit)
}

/** Godziny widziane z perspektywy jednego dnia (`T2`). */
sealed interface EventTime {
    data object AllDay : EventTime

    /** „10:30–11:00" albo samo „10:30", gdy wydarzenie nie trwa. */
    data class Hours(val text: String) : EventTime

    /** Zaczyna się tego dnia, kończy później. */
    data class From(val time: String) : EventTime

    /** Zaczęło się wcześniej, kończy tego dnia. */
    data class Until(val time: String) : EventTime
}

fun eventTimeOn(event: CalendarEvent, day: LocalDate, zone: ZoneId): EventTime {
    if (event.allDay) return EventTime.AllDay
    val begin = timeFormatter.format(event.begin.atZone(zone))
    val end = timeFormatter.format(event.end.atZone(zone))
    val startsEarlier = event.firstDay(zone) < day
    val endsLater = event.lastDay(zone) > day
    return when {
        startsEarlier && endsLater -> EventTime.AllDay
        startsEarlier -> EventTime.Until(end)
        endsLater -> EventTime.From(begin)
        event.end <= event.begin -> EventTime.Hours(begin)
        else -> EventTime.Hours("$begin–$end")
    }
}

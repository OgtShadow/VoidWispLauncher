package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.calendar.calendarDayOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val polish = Locale.forLanguageTag("pl-PL")
private val dayFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM", polish)

/** Teksty wierszy sekcji Kalendarz; z zewnątrz, żeby dostawca dał się testować na JVM. */
data class CalendarSearchTexts(
    val today: String,
    val tomorrow: String,
    val dayAfterTomorrow: String,
    val openDay: (day: String) -> String
)

/**
 * Dostawca sekcji Kalendarz (Etap 15). Czyta z pamięci, więc nie włącza wygaszania.
 *
 * Wiersz „Otwórz kalendarz: jutro" (`T3`) nie wymaga zgody — tylko otwiera aplikację kalendarza.
 */
class CalendarSearchProvider(
    private val texts: CalendarSearchTexts,
    private val today: () -> LocalDate = LocalDate::now
) : SearchProvider {
    override val section = SearchSection.CALENDAR

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        val now = today()
        val day = calendarDayOf(query.normalized, now) ?: return emptyList()
        return listOf(openDayResult(day, now))
    }

    private fun openDayResult(day: LocalDate, now: LocalDate) = SearchResult(
        id = "calendar:open",
        title = texts.openDay(
            when (ChronoUnit.DAYS.between(now, day)) {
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

package com.ogtshadow.voidwisplauncher.calendar

import com.ogtshadow.voidwisplauncher.apps.searchWords
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

private const val MIN_DAY_QUERY_LENGTH = 3

/** Słowa po normalizacji; formy z biernika, bo pisze się też „w środę". */
private val relativeDays: List<Pair<String, Long>> = listOf(
    "dzis" to 0L,
    "dzisiaj" to 0L,
    "jutro" to 1L,
    "pojutrze" to 2L
)
private val weekdays: List<Pair<String, DayOfWeek>> = listOf(
    "poniedzialek" to DayOfWeek.MONDAY,
    "wtorek" to DayOfWeek.TUESDAY,
    "sroda" to DayOfWeek.WEDNESDAY,
    "srode" to DayOfWeek.WEDNESDAY,
    "czwartek" to DayOfWeek.THURSDAY,
    "piatek" to DayOfWeek.FRIDAY,
    "sobota" to DayOfWeek.SATURDAY,
    "sobote" to DayOfWeek.SATURDAY,
    "niedziela" to DayOfWeek.SUNDAY,
    "niedziele" to DayOfWeek.SUNDAY
)
private val dayPrepositions = setOf("w", "we", "na")

/**
 * Dzień, o który pyta zapytanie (`T1`), albo `null`. Wystarczą trzy pierwsze litery. Dzień
 * tygodnia to zawsze najbliższy nadchodzący — na dzisiejszy jest „dziś".
 */
fun calendarDayOf(normalizedQuery: String, today: LocalDate): LocalDate? {
    val words = searchWords(normalizedQuery)
    val word = when (words.size) {
        1 -> words[0]
        2 -> words[1].takeIf { words[0] in dayPrepositions }
        else -> null
    }
    if (word == null || word.length < MIN_DAY_QUERY_LENGTH) return null
    relativeDays.firstOrNull { (name, _) -> name.startsWith(word) }
        ?.let { (_, offset) -> return today.plusDays(offset) }
    return weekdays.firstOrNull { (name, _) -> name.startsWith(word) }
        ?.let { (_, dayOfWeek) -> today.with(TemporalAdjusters.next(dayOfWeek)) }
}

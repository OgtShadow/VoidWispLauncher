package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.calendar.CALENDAR_EVENT_LIMIT
import com.ogtshadow.voidwisplauncher.contacts.CONTACT_RESULT_LIMIT
import com.ogtshadow.voidwisplauncher.contacts.NumberActionId

/**
 * Limit sekcji pomocniczych. Między sekcjami przeskakuje się paskiem kategorii, więc limit tylko
 * chroni przed bardzo długą listą, a nie pilnuje miejsca na ekranie.
 */
const val SECTION_RESULT_LIMIT = 15

/**
 * Ile wyników z danej sekcji trafia na listę. Brak wpisu znaczy „bez limitu".
 *
 * Aplikacje celowo nie mają limitu — pasek zastępuje pełną listę aplikacji, więc obcinanie jej
 * zabrałoby funkcję, którą dziś spełnia. Limity mają sens dopiero dla sekcji pomocniczych.
 */
val defaultSectionLimits: Map<SearchSection, Int> = mapOf(
    SearchSection.ANSWERS to 1,
    // Dostawca sam ogranicza kontakty do CONTACT_RESULT_LIMIT; dwa dodatkowe miejsca to wiersze
    // „Zadzwoń pod…" i „Dodaj kontakt", które mają się zmieścić zawsze.
    SearchSection.CONTACTS to CONTACT_RESULT_LIMIT + NumberActionId.entries.size,
    // Ostatnie miejsce to wiersz „Otwórz kalendarz", który ma się zmieścić zawsze.
    SearchSection.CALENDAR to CALENDAR_EVENT_LIMIT + 1,
    SearchSection.LAUNCHER to SECTION_RESULT_LIMIT,
    SearchSection.SHORTCUTS to SECTION_RESULT_LIMIT,
    SearchSection.SETTINGS to SECTION_RESULT_LIMIT,
    SearchSection.ACTIONS to 4
)

/**
 * Porządkuje wyniki według kolejności sekcji i obcina każdą sekcję do jej limitu.
 * Kolejność wyników wewnątrz sekcji jest zachowana — o niej decyduje dostawca.
 *
 * Funkcja jest ogólna, żeby dało się ją przetestować bez typów Androida.
 */
fun <T> limitResultsPerSection(
    results: List<T>,
    sectionOf: (T) -> SearchSection,
    limits: Map<SearchSection, Int> = defaultSectionLimits
): List<T> {
    if (results.isEmpty()) return results
    // Enum porównuje się po kolejności deklaracji, więc sortowanie kluczy daje kolejność sekcji.
    return results
        .groupBy(sectionOf)
        .toSortedMap()
        .flatMap { (section, sectionResults) ->
            val limit = limits[section] ?: sectionResults.size
            if (limit <= 0) emptyList() else sectionResults.take(limit)
        }
}

/**
 * Nagłówki sekcji mają sens tylko wtedy, gdy jest co rozróżniać. Przy jednej sekcji są czystą
 * dekoracją, a zasady stylu każą ją usuwać.
 */
fun <T> shouldShowSectionHeaders(results: List<T>, sectionOf: (T) -> SearchSection): Boolean =
    results.mapTo(mutableSetOf(), sectionOf).size > 1

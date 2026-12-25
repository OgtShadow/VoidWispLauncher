package com.ogtshadow.voidwisplauncher.search

/**
 * Tryb wymuszony prefiksem na początku tekstu (`D1`).
 *
 * @param sections sekcje odpytywane w tym trybie; `null` — wszystkie.
 */
enum class SearchMode(val sections: Set<SearchSection>?) {
    ALL(null),

    /** `=` — kalkulator i konwerter. */
    CALCULATOR(setOf(SearchSection.ANSWERS)),

    /** `@` — kontakty. */
    CONTACTS(setOf(SearchSection.CONTACTS)),

    /** `>` — ustawienia i akcje launchera. */
    LAUNCHER(setOf(SearchSection.LAUNCHER))
}

/** Rozpoznany tryb i tekst bez prefiksu. */
data class ParsedSearch(val mode: SearchMode, val body: String)

fun parseSearch(raw: String): ParsedSearch {
    val text = raw.trimStart()
    return when (text.firstOrNull()) {
        // Kalkulator dostaje tekst z `=`, bo znak wyłącza jego własne ostrożności
        // (działanie podobne do numeru telefonu albo daty).
        '=' -> ParsedSearch(SearchMode.CALCULATOR, text)
        '@' -> ParsedSearch(SearchMode.CONTACTS, text.drop(1))
        '>' -> ParsedSearch(SearchMode.LAUNCHER, text.drop(1))
        else -> ParsedSearch(SearchMode.ALL, raw)
    }
}

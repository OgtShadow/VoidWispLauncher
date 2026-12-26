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

    /** `>` — akcje launchera i ustawienia telefonu. */
    LAUNCHER(setOf(SearchSection.LAUNCHER, SearchSection.SETTINGS)),

    /** `!w tekst` — konkretna wyszukiwarka; samo `!` — lista wyszukiwarek. */
    ENGINE(setOf(SearchSection.ACTIONS)),

    /** `?` — pytanie do aplikacji AI. */
    AI(setOf(SearchSection.ACTIONS))
}

private val builtInEngineKeys = builtInSearchEngines.mapTo(HashSet(), SearchEngine::key)

/**
 * Rozpoznany tryb i tekst bez prefiksu.
 *
 * @param engineKey w trybie [SearchMode.ENGINE] skrót wyszukiwarki; przy pustym [body] może być
 *   dopiero jego początkiem.
 */
data class ParsedSearch(val mode: SearchMode, val body: String, val engineKey: String? = null)

/** @param engineKeys skróty znanych wyszukiwarek; nieznany skrót to zwykły tekst. */
fun parseSearch(raw: String, engineKeys: Set<String> = builtInEngineKeys): ParsedSearch {
    val text = raw.trimStart()
    return when (text.firstOrNull()) {
        // Kalkulator dostaje tekst z `=`, bo znak wyłącza jego własne ostrożności
        // (działanie podobne do numeru telefonu albo daty).
        '=' -> ParsedSearch(SearchMode.CALCULATOR, text)
        '@' -> ParsedSearch(SearchMode.CONTACTS, text.drop(1))
        '>' -> ParsedSearch(SearchMode.LAUNCHER, text.drop(1))
        '?' -> ParsedSearch(SearchMode.AI, text.drop(1))
        '!' -> parseEngineSearch(text.drop(1), engineKeys) ?: ParsedSearch(SearchMode.ALL, raw)
        else -> ParsedSearch(SearchMode.ALL, raw)
    }
}

private fun parseEngineSearch(text: String, engineKeys: Set<String>): ParsedSearch? {
    val key = text.substringBefore(' ').lowercase()
    val isKnown = if (' ' in text) key in engineKeys else engineKeys.any { it.startsWith(key) }
    if (!isKnown) return null
    return ParsedSearch(
        mode = SearchMode.ENGINE,
        body = text.substringAfter(' ', missingDelimiterValue = ""),
        engineKey = key
    )
}

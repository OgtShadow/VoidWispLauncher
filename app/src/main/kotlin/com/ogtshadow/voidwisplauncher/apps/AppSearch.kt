package com.ogtshadow.voidwisplauncher.apps

import java.text.Normalizer
import java.util.Locale

private val diacriticMarks = Regex("\\p{M}+")

fun normalizeAppSearchText(text: String): String {
    val expandedPolishL = text.replace('ł', 'l').replace('Ł', 'L')
    return Normalizer.normalize(expandedPolishL, Normalizer.Form.NFD)
        .replace(diacriticMarks, "")
        .lowercase(Locale.ROOT)
}

fun <T> filterLauncherApps(
    apps: List<T>,
    query: String,
    labelOf: (T) -> String
): List<T> {
    val normalizedQuery = normalizeAppSearchText(query.trim())
    if (normalizedQuery.isEmpty()) return apps

    return apps.filter { app ->
        normalizeAppSearchText(labelOf(app)).contains(normalizedQuery)
    }
}

fun filterLauncherAppSearch(
    apps: List<LauncherApp>,
    hiddenApps: List<LauncherApp>,
    query: String,
    appTags: Map<String, List<String>> = emptyMap()
): List<LauncherApp> {
    val normalizedQuery = normalizeAppSearchText(query.trim())
    if (normalizedQuery.isEmpty()) return apps
    val hiddenKeys = hiddenApps.mapTo(HashSet(), LauncherApp::stableKey)
    val visibleApps = if (includeHiddenAppsForSearchQuery(query)) {
        apps
    } else {
        apps.filterNot { app -> app.stableKey in hiddenKeys }
    }
    val sortedNameMatches = sortLauncherSearchResults(
        apps = visibleApps,
        normalizedQuery = normalizedQuery,
        labelOf = LauncherApp::label,
        stableKeyOf = LauncherApp::stableKey,
        // Ukryta aplikacja ma się odnaleźć, gdy ktoś jej świadomie szuka — luźny skrót z kilku
        // liter to za mało, żeby ją odsłonić.
        acceptMatch = { app, match ->
            match != AppSearchMatch.ABBREVIATION || app.stableKey !in hiddenKeys
        }
    )
    val nameMatchKeys = sortedNameMatches.mapTo(HashSet(), LauncherApp::stableKey)
    val tagMatches = visibleApps.filter { app ->
        app.stableKey !in nameMatchKeys &&
            appTagsMatchQuery(appTags[app.stableKey].orEmpty(), query)
    }
    val sortedTagMatches = sortLauncherApps(
        tagMatches,
        LauncherApp::label,
        LauncherApp::stableKey
    )
    return sortedNameMatches + sortedTagMatches
}

/**
 * Jak dobrze nazwa pasuje do zapytania. Kolejność stałych to kolejność w wynikach: lepsze
 * dopasowanie zawsze stoi wyżej, a dopiero w obrębie jednego poziomu decyduje alfabet.
 */
enum class AppSearchMatch {
    /** Nazwa zaczyna się od zapytania: `goo` → Google. */
    PREFIX,

    /** Któreś słowo nazwy zaczyna się od zapytania: `maps` → Google Maps (A1). */
    WORD_PREFIX,

    /** Zapytanie to początek inicjałów nazwy: `sp` → Sklep Play (A2). */
    INITIALS,

    /** Zapytanie występuje gdzieś w środku nazwy: `mail` → Gmail. */
    CONTAINS,

    /** Litery zapytania stoją po kolei w pierwszym słowie, od jego początku: `klk` → Kalkulator (A2). */
    ABBREVIATION
}

/** Inicjały i skróty z jednej litery dopasowałyby prawie wszystko. */
private const val MIN_ABBREVIATION_LENGTH = 2

private val searchWordSeparators = Regex("[^\\p{L}\\p{N}]+")

/** Słowa znormalizowanego tekstu; separatorem jest wszystko, co nie jest literą ani cyfrą. */
fun searchWords(normalizedText: String): List<String> =
    normalizedText.split(searchWordSeparators).filter(String::isNotEmpty)

/**
 * Najlepsze dopasowanie nazwy do zapytania albo `null`, gdy nazwa nie pasuje wcale.
 * Oba argumenty muszą być już po [normalizeAppSearchText].
 */
fun appSearchMatch(normalizedLabel: String, normalizedQuery: String): AppSearchMatch? {
    if (normalizedQuery.isEmpty()) return null
    if (normalizedLabel.startsWith(normalizedQuery)) return AppSearchMatch.PREFIX

    val labelWords = searchWords(normalizedLabel)
    val queryWords = searchWords(normalizedQuery)
    if (queryWords.isEmpty()) {
        return if (normalizedLabel.contains(normalizedQuery)) AppSearchMatch.CONTAINS else null
    }
    if (wordsStartWith(labelWords, queryWords)) return AppSearchMatch.WORD_PREFIX

    val compactQuery = queryWords.joinToString("")
    if (
        compactQuery.length >= MIN_ABBREVIATION_LENGTH &&
        labelWords.size >= 2 &&
        labelWords.joinToString("") { it.take(1) }.startsWith(compactQuery)
    ) {
        return AppSearchMatch.INITIALS
    }
    if (normalizedLabel.contains(normalizedQuery)) return AppSearchMatch.CONTAINS

    val firstWord = labelWords.firstOrNull()
    if (
        queryWords.size == 1 &&
        compactQuery.length >= MIN_ABBREVIATION_LENGTH &&
        firstWord != null &&
        isAbbreviationOf(compactQuery, firstWord)
    ) {
        return AppSearchMatch.ABBREVIATION
    }
    return null
}

/**
 * Czy kolejne słowa zapytania są początkami kolejnych słów nazwy, zaczynając od dowolnego słowa:
 * `go ma` → Google Maps, `maps` → Google Maps, ale nie `maps go`.
 */
private fun wordsStartWith(labelWords: List<String>, queryWords: List<String>): Boolean {
    if (queryWords.size > labelWords.size) return false
    return (0..labelWords.size - queryWords.size).any { start ->
        queryWords.indices.all { offset -> labelWords[start + offset].startsWith(queryWords[offset]) }
    }
}

/** Pierwsza litera musi się zgadzać, reszta liter zapytania ma wystąpić w słowie po kolei. */
private fun isAbbreviationOf(abbreviation: String, word: String): Boolean {
    if (word.isEmpty() || abbreviation.first() != word.first()) return false
    var wordIndex = 1
    for (index in 1 until abbreviation.length) {
        val found = word.indexOf(abbreviation[index], startIndex = wordIndex)
        if (found < 0) return false
        wordIndex = found + 1
    }
    return true
}

fun includeHiddenAppsForSearchQuery(query: String): Boolean =
    query.trim().length >= 2

fun appTagsMatchQuery(tags: List<String>, query: String): Boolean {
    val normalizedQuery = normalizeAppSearchText(query.trim())
    if (normalizedQuery.isEmpty()) return false
    return tags.any { tag ->
        normalizeAppSearchText(tag).contains(normalizedQuery)
    }
}

/**
 * Zostawia aplikacje, których nazwa pasuje do zapytania, i układa je poziomami [AppSearchMatch],
 * a w obrębie poziomu alfabetycznie.
 *
 * @param acceptMatch pozwala odrzucić konkretne dopasowanie (np. skrót dla ukrytej aplikacji).
 */
fun <T> sortLauncherSearchResults(
    apps: List<T>,
    normalizedQuery: String,
    labelOf: (T) -> String,
    stableKeyOf: (T) -> String = labelOf,
    acceptMatch: (T, AppSearchMatch) -> Boolean = { _, _ -> true }
): List<T> {
    val appsByMatch = HashMap<AppSearchMatch, MutableList<T>>()
    for (app in apps) {
        val match = appSearchMatch(normalizeAppSearchText(labelOf(app)), normalizedQuery) ?: continue
        if (acceptMatch(app, match)) appsByMatch.getOrPut(match) { mutableListOf() } += app
    }
    return AppSearchMatch.entries.flatMap { match ->
        sortLauncherApps(appsByMatch[match].orEmpty(), labelOf, stableKeyOf)
    }
}

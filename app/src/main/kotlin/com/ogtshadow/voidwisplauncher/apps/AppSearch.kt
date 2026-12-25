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
fun appSearchMatch(normalizedLabel: String, normalizedQuery: String): AppSearchMatch? =
    appSearchMatch(
        normalizedLabel = normalizedLabel,
        labelWords = searchWords(normalizedLabel),
        normalizedQuery = normalizedQuery,
        queryWords = searchWords(normalizedQuery)
    )

/** Wariant dla list: słowa nazwy i zapytania policzone raz, poza pętlą. */
fun appSearchMatch(
    normalizedLabel: String,
    labelWords: List<String>,
    normalizedQuery: String,
    queryWords: List<String>
): AppSearchMatch? {
    if (normalizedQuery.isEmpty()) return null
    if (normalizedLabel.startsWith(normalizedQuery)) return AppSearchMatch.PREFIX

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

/** Dłuższy tekst to raczej wklejone zdanie niż druga nazwa aplikacji. */
private const val MAX_ALIAS_LENGTH = 30

/**
 * Alias, który można dodać aplikacji, gdy zapytanie nic nie znalazło (`U5`); `null`, gdy tekst się
 * na niego nie nadaje. Przecinek rozdziela tagi w edycji, więc nie może być częścią aliasu.
 */
fun aliasFromQuery(query: String): String? =
    query.replace(',', ' ').trim().replace(Regex("\\s+"), " ")
        .takeIf { it.length in 2..MAX_ALIAS_LENGTH && it.any(Char::isLetter) }

fun includeHiddenAppsForSearchQuery(query: String): Boolean =
    query.trim().length >= 2

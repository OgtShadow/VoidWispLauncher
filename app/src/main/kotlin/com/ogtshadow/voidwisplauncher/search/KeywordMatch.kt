package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.AppSearchMatch
import com.ogtshadow.voidwisplauncher.apps.appSearchMatch

/** Dopasowania dość pewne, żeby pokazać wynik obok aplikacji. Skróty i inicjały to za mało. */
private val acceptedKeywordMatches = setOf(AppSearchMatch.PREFIX, AppSearchMatch.WORD_PREFIX)

/**
 * Pozycje, których któreś hasło pasuje do zapytania, od najlepszego dopasowania; przy remisie
 * zostaje kolejność wejściowa. Hasła muszą być już znormalizowane.
 */
internal fun <T> List<T>.matchingKeywords(
    normalizedQuery: String,
    keywordsOf: (T) -> List<String>
): List<T> = mapNotNull { item ->
    keywordsOf(item)
        .mapNotNull { keyword -> appSearchMatch(keyword, normalizedQuery) }
        .filter { it in acceptedKeywordMatches }
        .minOrNull()
        ?.let { bestMatch -> item to bestMatch }
}
    .sortedBy { (_, bestMatch) -> bestMatch }
    .map { (item, _) -> item }

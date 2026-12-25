package com.ogtshadow.voidwisplauncher.search

/**
 * Jeden element listy wyników w kolejności indeksów `LazyColumn`. Lista i pasek kategorii liczą
 * pozycje z tej samej listy, więc nie mogą się rozjechać.
 */
sealed interface SearchListEntry {
    /** Klucz elementu `LazyColumn`, unikalny w obrębie listy. */
    val key: String

    data class Result(val result: SearchResult) : SearchListEntry {
        override val key: String get() = result.id
    }

    data class Header(val section: SearchSection) : SearchListEntry {
        override val key: String get() = "section:${section.name}"
    }
}

/** Gdzie w liście zaczyna się sekcja: indeks jej pierwszego wiersza z wynikiem. */
data class SearchSectionPosition(
    val section: SearchSection,
    val itemIndex: Int
)

/**
 * Rozkłada wyniki (już uporządkowane sekcjami przez rejestr) na elementy listy.
 *
 * Lista wyników jest odwrócona — pierwszy element stoi przy polu wyszukiwania — więc nagłówek
 * sekcji idzie **za** jej wierszami, żeby na ekranie stał nad nimi.
 */
fun searchListEntries(results: List<SearchResult>, showHeaders: Boolean): List<SearchListEntry> {
    if (results.isEmpty()) return emptyList()
    val entries = ArrayList<SearchListEntry>(results.size + if (showHeaders) SearchSection.entries.size else 0)
    results.forEachIndexed { index, result ->
        entries += SearchListEntry.Result(result)
        val sectionEnds = index == results.lastIndex || results[index + 1].section != result.section
        if (showHeaders && sectionEnds) entries += SearchListEntry.Header(result.section)
    }
    return entries
}

/** Początek każdej sekcji obecnej w liście, w kolejności listy. */
fun searchSectionPositions(entries: List<SearchListEntry>): List<SearchSectionPosition> {
    val positions = ArrayList<SearchSectionPosition>()
    entries.forEachIndexed { index, entry ->
        if (entry is SearchListEntry.Result && positions.lastOrNull()?.section != entry.result.section) {
            positions += SearchSectionPosition(entry.result.section, index)
        }
    }
    return positions
}

/**
 * Sekcja bieżąca przy danym przewinięciu: ta, do której należy pierwszy widoczny element (przy
 * odwróconej liście — najbliższy polu). Nagłówek należy do sekcji, nad którą stoi.
 */
fun activeSearchSection(
    firstVisibleItemIndex: Int,
    positions: List<SearchSectionPosition>
): SearchSection? =
    positions.lastOrNull { it.itemIndex <= firstVisibleItemIndex }?.section
        ?: positions.firstOrNull()?.section

/**
 * Która sekcja leży pod palcem na pasku kategorii: indeks od dołu albo `null` nad ostatnią ikoną.
 *
 * Ikony mają po [preferredItemHeight], a gdy się nie mieszczą, dzielą wysokość paska po równo.
 */
fun categoryRailIndexAt(
    y: Float,
    railHeight: Float,
    itemCount: Int,
    preferredItemHeight: Float
): Int? {
    if (itemCount == 0 || railHeight <= 0f) return null
    val itemHeight = minOf(preferredItemHeight, railHeight / itemCount)
    return ((railHeight - y) / itemHeight).toInt().coerceAtLeast(0).takeIf { it < itemCount }
}

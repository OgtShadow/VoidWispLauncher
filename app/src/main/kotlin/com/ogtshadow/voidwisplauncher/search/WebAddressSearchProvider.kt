package com.ogtshadow.voidwisplauncher.search

/**
 * Wiersz „Otwórz github.com" (`W1`). Stoi w ostatniej sekcji, więc aplikacja o pasującej nazwie
 * (`booking.com`) nadal jest pierwsza.
 *
 * @param titleOf napis wiersza dla wpisanego adresu.
 */
class WebAddressSearchProvider(private val titleOf: (address: String) -> String) : SearchProvider {
    override val section = SearchSection.ACTIONS

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        // Prefiks to jawny wybór: `!w onet.pl` ma szukać w Wikipedii.
        if (query.mode != SearchMode.ALL) return emptyList()
        val address = webAddressOf(query.raw) ?: return emptyList()
        return listOf(
            SearchResult(
                id = "url",
                title = titleOf(address.display),
                subtitle = null,
                section = SearchSection.ACTIONS,
                payload = SearchResultPayload.OpenUrl(address.url, address.display)
            )
        )
    }
}

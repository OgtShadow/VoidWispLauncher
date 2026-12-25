package com.ogtshadow.voidwisplauncher.search

/** Teksty wierszy; z zewnątrz, żeby dostawca dał się testować na JVM. */
data class WebSearchTexts(
    val searchWith: (engineName: String, text: String) -> String,
    val askAi: (text: String) -> String
)

/**
 * Wiersze dla prefiksów `!` i `?` (`S1`, `S2`, `S5`). Bez prefiksu nic nie zwraca — zwykłe
 * zapytanie ma przyciski pod polem. Samo pisanie niczego nie wysyła; dopiero wybranie wiersza.
 */
class WebSearchProvider(
    private val texts: WebSearchTexts,
    private val engines: () -> List<SearchEngine> = { builtInSearchEngines }
) : SearchProvider {
    override val section = SearchSection.ACTIONS

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        val text = query.raw.trim()
        return when (query.mode) {
            SearchMode.ENGINE -> if (text.isEmpty()) {
                engines().filter { it.key.startsWith(query.engineKey.orEmpty()) }.map(::engineHint)
            } else {
                engines().filter { it.key == query.engineKey }.map { engineSearch(it, text) }
            }

            SearchMode.AI -> if (text.isEmpty()) {
                emptyList()
            } else {
                listOf(result("ai", texts.askAi(text), SearchResultPayload.AskAi(text)))
            }

            else -> emptyList()
        }
    }

    private fun engineSearch(engine: SearchEngine, text: String) = result(
        id = engine.key,
        title = texts.searchWith(engine.name, text),
        payload = SearchResultPayload.WebSearch(engine.key, text)
    )

    /** Wybranie wpisuje prefiks do pola, żeby można było pisać dalej. */
    private fun engineHint(engine: SearchEngine) = result(
        id = engine.key,
        title = engine.name,
        subtitle = "!${engine.key}",
        payload = SearchResultPayload.FillQuery("!${engine.key} ")
    )

    private fun result(
        id: String,
        title: String,
        payload: SearchResultPayload,
        subtitle: String? = null
    ) = SearchResult(
        id = "web:$id",
        title = title,
        subtitle = subtitle,
        section = SearchSection.ACTIONS,
        payload = payload
    )
}

package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.normalizeAppSearchText
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Zapytanie w postaci gotowej dla dostawców: [raw] tak, jak je wpisano, ale bez prefiksu trybu
 * (akcje przekazują dalej dokładnie ten tekst), [normalized] bez polskich znaków i wielkości liter (dopasowania).
 */
data class SearchQuery(
    val raw: String,
    val normalized: String,
    val mode: SearchMode = SearchMode.ALL,
    val engineKey: String? = null
) {
    /** Nie ma czego szukać. Sam prefiks to już zapytanie: `>` pokazuje wszystkie akcje. */
    val isBlank: Boolean get() = normalized.isEmpty() && mode == SearchMode.ALL

    companion object {
        fun of(
            text: String,
            engines: List<SearchEngine> = builtInSearchEngines
        ): SearchQuery {
            val parsed = parseSearch(text, engines.mapTo(HashSet(), SearchEngine::key))
            return SearchQuery(
                raw = parsed.body,
                normalized = normalizeAppSearchText(parsed.body.trim()),
                mode = parsed.mode,
                engineKey = parsed.engineKey
            )
        }
    }
}

/**
 * Źródło wyników paska. Jeden dostawca obsługuje jedną sekcję.
 *
 * Dostawca sam trzyma swoje źródło danych (migawkę aplikacji, `ContentResolver`, cokolwiek) —
 * rejestr nic o nim nie wie. Dzięki temu dołożenie nowego typu wyników to nowy plik, bez zmian
 * w rejestrze i w ekranie.
 *
 * Implementacja musi być bezpieczna do wywołania na [kotlinx.coroutines.Dispatchers.IO] i musi
 * reagować na anulowanie — rejestr przerywa wyszukiwanie, gdy zapytanie się zmieni.
 */
interface SearchProvider {
    val section: SearchSection

    /**
     * Czy dostawca sięga po wolne źródło: sieć, dysk, `ContentResolver`.
     *
     * Decyduje o tym, czy pasek wygasza zapytanie przed odpytaniem dostawców. Dopóki wszystkie
     * źródła są w pamięci, wygaszanie tylko dokłada opóźnienia do pisania, więc jest wyłączone.
     */
    val isSlow: Boolean get() = false

    suspend fun search(query: SearchQuery): List<SearchResult>
}

/**
 * Odpytuje wszystkich dostawców równolegle i scala ich wyniki w jedną listę z limitami sekcji.
 *
 * Błędy celowo nie są tu tłumione: rejestr ma pozostać czysty i testowalny, a o zamianie wyjątku
 * na komunikat decyduje warstwa, która zna zasoby tekstowe.
 */
class SearchProviderRegistry(
    private val providers: List<SearchProvider>,
    private val limits: Map<SearchSection, Int> = defaultSectionLimits
) {
    /**
     * Ile czekać od ostatniego znaku przed odpytaniem dostawców. Zero, dopóki wszyscy dostawcy
     * czytają z pamięci — wygaszanie włącza się samo, gdy dojdzie pierwszy wolny dostawca.
     */
    val debounceMillis: Long =
        if (providers.any(SearchProvider::isSlow)) SLOW_PROVIDER_DEBOUNCE_MILLIS else 0L

    suspend fun search(query: SearchQuery): List<SearchResult> {
        if (query.isBlank) return emptyList()

        val collected = coroutineScope {
            providers
                .filter { provider -> query.mode.sections?.contains(provider.section) ?: true }
                .map { provider -> async { provider.search(query) } }
                .awaitAll()
                .flatten()
        }
        // Domysł nie może wyprzedzić pewnego trafienia z innej sekcji, bo Enter uruchamia pierwszy
        // wynik: „pogoda" ma otworzyć pogodę, a nie aplikację o podobnej nazwie.
        val certain = collected.filterNot(SearchResult::isGuess)
        return limitResultsPerSection(
            results = certain.ifEmpty { collected },
            sectionOf = SearchResult::section,
            // Limity pilnują miejsca między sekcjami; w trybie niczego nie zasłaniają.
            limits = if (query.mode == SearchMode.ALL) limits else emptyMap()
        )
    }

    companion object {
        const val SLOW_PROVIDER_DEBOUNCE_MILLIS = 180L
    }
}

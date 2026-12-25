package com.ogtshadow.voidwisplauncher.search

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Wyszukiwarka dostępna po prefiksie `!skrót` (`S1`).
 *
 * @param key skrót bez wykrzyknika, małymi literami; jednocześnie identyfikator.
 * @param template adres `https://` z jednym `%s` w miejscu szukanego tekstu.
 */
data class SearchEngine(
    val key: String,
    val name: String,
    val template: String
)

private const val QUERY_PLACEHOLDER = "%s"

/** Pierwsza na liście jest domyślna, dopóki ktoś nie wybierze innej. */
val builtInSearchEngines: List<SearchEngine> = listOf(
    SearchEngine("g", "Google", "https://www.google.com/search?q=%s"),
    SearchEngine("d", "DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    SearchEngine("w", "Wikipedia", "https://pl.wikipedia.org/w/index.php?search=%s"),
    SearchEngine("yt", "YouTube", "https://www.youtube.com/results?search_query=%s"),
    SearchEngine("gh", "GitHub", "https://github.com/search?q=%s"),
    SearchEngine("m", "Mapy", "https://www.google.com/maps/search/?api=1&query=%s")
)

/** Adres wyszukiwania; odstępy jako `%20`, bo `+` działa tylko w części po znaku zapytania. */
fun SearchEngine.urlFor(text: String): String = template.replace(
    QUERY_PLACEHOLDER,
    URLEncoder.encode(text.trim(), StandardCharsets.UTF_8.name()).replace("+", "%20")
)

/** Wszystkie dostępne wyszukiwarki i ta, której używa przycisk pod polem (`S4`). */
data class SearchEngineSettings(
    val engines: List<SearchEngine> = builtInSearchEngines,
    val defaultKey: String? = null
) {
    /** Usunięta albo nieznana domyślna wraca do pierwszej na liście. */
    val defaultEngine: SearchEngine
        get() = engines.firstOrNull { it.key == defaultKey } ?: engines.first()

    fun find(key: String): SearchEngine? = engines.firstOrNull { it.key == key }
}

package com.ogtshadow.voidwisplauncher.search

import java.net.URI
import java.net.URISyntaxException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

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

/** Strona główna wyszukiwarki: sam serwer z szablonu, bez ścieżki wyszukiwania. */
val SearchEngine.homeUrl: String
    get() = "https://" + template.removePrefix("https://").substringBefore('?').substringBefore('/') + "/"

/** Wszystkie dostępne wyszukiwarki i ta, której używa przycisk pod polem (`S4`). */
data class SearchEngineSettings(
    val custom: List<SearchEngine> = emptyList(),
    val defaultKey: String? = null
) {
    val engines: List<SearchEngine> = builtInSearchEngines + custom

    /** Usunięta albo nieznana domyślna wraca do pierwszej na liście. */
    val defaultEngine: SearchEngine
        get() = engines.firstOrNull { it.key == defaultKey } ?: engines.first()

    fun find(key: String): SearchEngine? = engines.firstOrNull { it.key == key }
}

/** Dlaczego własnej wyszukiwarki nie da się zapisać (`S3`). */
enum class SearchEngineError { NAME, KEY, KEY_TAKEN, TEMPLATE }

private val engineKeyPattern = Regex("[a-z0-9]{1,10}")

/** Ujednolica to, co wpisano w formularzu: skrót bez `!` i małymi literami. */
fun searchEngineFromInput(name: String, key: String, template: String) = SearchEngine(
    key = key.trim().removePrefix("!").lowercase(),
    name = name.trim(),
    template = template.trim()
)

/** @param takenKeys skróty innych wyszukiwarek, także wbudowanych. */
fun validateSearchEngine(engine: SearchEngine, takenKeys: Set<String>): SearchEngineError? = when {
    engine.name.isEmpty() -> SearchEngineError.NAME
    !engineKeyPattern.matches(engine.key) -> SearchEngineError.KEY
    engine.key in takenKeys -> SearchEngineError.KEY_TAKEN
    !isValidTemplate(engine.template) -> SearchEngineError.TEMPLATE
    else -> null
}

/** Tylko `https`, jedno `%s` i to poza nazwą serwera — inaczej tekst wybierałby stronę. */
private fun isValidTemplate(template: String): Boolean {
    if (!template.startsWith("https://")) return false
    if (template.split(QUERY_PLACEHOLDER).size != 2) return false
    fun hostWith(text: String): String? = try {
        URI(template.replace(QUERY_PLACEHOLDER, text)).host
    } catch (_: URISyntaxException) {
        null
    }
    val host = hostWith("a")
    return host != null && '.' in host && host == hostWith("b")
}

fun encodeSearchEngines(engines: List<SearchEngine>): String {
    val array = JSONArray()
    engines.forEach { engine ->
        array.put(
            JSONObject()
                .put("key", engine.key)
                .put("name", engine.name)
                .put("template", engine.template)
        )
    }
    return array.toString()
}

/** Uszkodzony zapis to brak własnych wyszukiwarek; wbudowane działają zawsze. */
fun decodeSearchEngines(json: String?): List<SearchEngine> = try {
    val array = JSONArray(json ?: "[]")
    List(array.length()) { index ->
        val entry = array.getJSONObject(index)
        SearchEngine(entry.getString("key"), entry.getString("name"), entry.getString("template"))
    }
} catch (_: JSONException) {
    emptyList()
}

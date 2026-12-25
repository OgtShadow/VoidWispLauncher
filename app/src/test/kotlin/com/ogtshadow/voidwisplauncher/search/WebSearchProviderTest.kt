package com.ogtshadow.voidwisplauncher.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebSearchProviderTest {
    private val provider = WebSearchProvider(
        texts = WebSearchTexts(searchWith = { name, text -> "$name: $text" }, askAi = { "AI: $it" })
    )

    private fun search(raw: String) = runBlocking { provider.search(SearchQuery.of(raw)) }

    @Test
    fun knownPrefixSearchesThatEngine() {
        val result = search("!w Kraków ").single()

        assertEquals("Wikipedia: Kraków", result.title)
        assertEquals(SearchResultPayload.WebSearch("w", "Kraków"), result.payload)
        assertEquals("YouTube: kot", search("!YT kot").single().title)
    }

    @Test
    fun barePrefixListsEngines() {
        assertEquals(builtInSearchEngines.size, search("!").size)
        assertEquals(listOf("Google", "GitHub"), search("!g").map(SearchResult::title))
        assertEquals(SearchResultPayload.FillQuery("!w "), search("!w").single().payload)
        assertEquals(1, search("!w ").size)
    }

    @Test
    fun unknownPrefixIsOrdinaryText() {
        val query = SearchQuery.of("!xyz kot")

        assertEquals(SearchMode.ALL, query.mode)
        assertEquals("!xyz kot", query.raw)
        assertTrue(search("!xyz kot").isEmpty())
        assertTrue(search("kot").isEmpty())
    }

    @Test
    fun questionMarkAsksAi() {
        assertEquals(SearchResultPayload.AskAi("jak ugotować ryż?"), search("? jak ugotować ryż?").single().payload)
        assertTrue(search("?").isEmpty())
    }

    @Test
    fun queryIsEncodedIntoTheUrl() {
        val google = builtInSearchEngines.first()

        assertEquals(
            "https://www.google.com/search?q=c%2B%2B%20%26%20%C5%82%C3%B3d%C5%BA%20100%25",
            google.urlFor(" c++ & łódź 100% ")
        )
        assertTrue(builtInSearchEngines.all { it.template.startsWith("https://") })
        assertEquals(builtInSearchEngines.size, builtInSearchEngines.map(SearchEngine::key).distinct().size)
    }
}

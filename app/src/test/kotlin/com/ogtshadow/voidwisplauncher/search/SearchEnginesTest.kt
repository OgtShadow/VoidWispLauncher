package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEnginesTest {
    private val allegro = SearchEngine("al", "Allegro", "https://allegro.pl/listing?string=%s")

    private fun errorFor(
        name: String = "Allegro",
        key: String = "al",
        template: String = allegro.template
    ) = validateSearchEngine(
        searchEngineFromInput(name, key, template),
        takenKeys = builtInSearchEngines.map(SearchEngine::key).toSet()
    )

    @Test
    fun inputIsTidiedBeforeSaving() {
        assertEquals(allegro, searchEngineFromInput(" Allegro ", " !AL", " ${allegro.template} "))
        assertEquals(null, errorFor())
    }

    @Test
    fun homePageIsTheServerOfTheEngine() {
        assertEquals("https://allegro.pl/", allegro.homeUrl)
        assertEquals("https://duckduckgo.com/", builtInSearchEngines.first { it.key == "d" }.homeUrl)
        assertEquals("https://a.pl/", allegro.copy(template = "https://a.pl?q=%s").homeUrl)
    }

    @Test
    fun invalidInputIsExplained() {
        assertEquals(SearchEngineError.NAME, errorFor(name = " "))
        assertEquals(SearchEngineError.KEY, errorFor(key = "a b"))
        assertEquals(SearchEngineError.KEY, errorFor(key = "żó"))
        assertEquals(SearchEngineError.KEY_TAKEN, errorFor(key = "yt"))
        listOf(
            "http://allegro.pl/?q=%s", "https://allegro.pl/", "https://a.pl/%s/%s",
            "https://%s.pl/", "https://%s", "javascript:%s", "https://bez-kropki/%s", "https:// a.pl/%s"
        ).forEach { assertEquals(it, SearchEngineError.TEMPLATE, errorFor(template = it)) }
    }

    @Test
    fun removedDefaultFallsBackToTheFirstEngine() {
        assertEquals(allegro, SearchEngineSettings(listOf(allegro), "al").defaultEngine)
        assertEquals("g", SearchEngineSettings(emptyList(), "al").defaultEngine.key)
    }

    @Test
    fun customPrefixWorksInTheBar() {
        val query = SearchQuery.of("!al klawiatura", SearchEngineSettings(listOf(allegro)).engines)

        assertEquals("al", query.engineKey)
        assertEquals("klawiatura", query.raw)
    }

    @Test
    fun enginesSurviveEncodingAndBrokenDataIsEmpty() {
        assertEquals(listOf(allegro), decodeSearchEngines(encodeSearchEngines(listOf(allegro))))
        assertTrue(decodeSearchEngines("{").isEmpty())
        assertTrue(decodeSearchEngines(null).isEmpty())
    }
}

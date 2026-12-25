package com.ogtshadow.voidwisplauncher.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherActionsTest {
    private fun matching(raw: String) = launcherActionsMatching(SearchQuery.of(raw).normalized)

    @Test
    fun matchesPolishKeywordsWithoutDiacritics() {
        assertEquals(listOf(LauncherActionId.WALLPAPER), matching("tapeta"))
        assertEquals(listOf(LauncherActionId.WALLPAPER), matching("Zmień tap"))
        assertEquals(listOf(LauncherActionId.BACKGROUND_PATTERN), matching("wzór"))
        assertEquals(listOf(LauncherActionId.HIDDEN_APPS), matching("ukryte"))
        assertEquals(listOf(LauncherActionId.WEATHER), matching("POGODA"))
    }

    @Test
    fun matchesAnyWordOfAKeyword() {
        assertEquals(listOf(LauncherActionId.BACKGROUND_PATTERN), matching("tła"))
        assertEquals(listOf(LauncherActionId.DEFAULT_LAUNCHER), matching("główny"))
        assertEquals(listOf(LauncherActionId.SEARCH_SETTINGS), matching("kontakty"))
        assertEquals(listOf(LauncherActionId.SEARCH_SETTINGS), matching("wyszuk"))
    }

    @Test
    fun betterMatchComesFirst() {
        // „launcher" to początek słowa kluczowego ustawień, a tylko drugie słowo „domyślny launcher".
        assertEquals(
            listOf(LauncherActionId.SETTINGS, LauncherActionId.DEFAULT_LAUNCHER),
            matching("launcher")
        )
    }

    @Test
    fun singleLetterAndLooseMatchesAreIgnored() {
        assertTrue(matching("t").isEmpty())
        // Inicjały i skróty nie wystarczą — „zt" to inicjały „zmień tapetę".
        assertTrue(matching("zt").isEmpty())
        // Środek słowa też nie: „peta" siedzi w „tapeta".
        assertTrue(matching("peta").isEmpty())
        assertTrue(matching("gmail").isEmpty())
    }

    @Test
    fun everyActionIsReachableByItsFirstKeyword() {
        LauncherActionId.entries.forEach { action ->
            assertTrue(action.name, action in matching(action.keywords.first()))
        }
    }

    @Test
    fun keywordsAreAlreadyNormalized() {
        LauncherActionId.entries.flatMap(LauncherActionId::keywords).forEach { keyword ->
            assertEquals(keyword, SearchQuery.of(keyword).normalized)
        }
    }

    @Test
    fun providerBuildsLauncherSectionResults() = runBlocking {
        val provider = LauncherActionSearchProvider(titleOf = { it.name.lowercase() })

        val results = provider.search(SearchQuery.of("pogoda"))

        assertEquals(1, results.size)
        val result = results.single()
        assertEquals("launcher:WEATHER", result.id)
        assertEquals("weather", result.title)
        assertEquals(SearchSection.LAUNCHER, result.section)
        assertEquals(SearchResultPayload.LauncherAction(LauncherActionId.WEATHER), result.payload)
        assertFalse(provider.isSlow)
    }

    @Test
    fun providerAddsSubtitleOnlyWhereGiven() = runBlocking {
        val provider = LauncherActionSearchProvider(
            titleOf = { it.name },
            subtitleOf = { action -> "3°C".takeIf { action == LauncherActionId.WEATHER } }
        )

        assertEquals("3°C", provider.search(SearchQuery.of("pogoda")).single().subtitle)
        assertEquals(null, provider.search(SearchQuery.of("tapeta")).single().subtitle)
    }

    @Test
    fun registryLimitsLauncherSection() = runBlocking {
        val registry = SearchProviderRegistry(
            listOf(LauncherActionSearchProvider(titleOf = { it.name }))
        )

        val results = registry.search(SearchQuery.of("launcher"))

        assertTrue(results.size <= defaultSectionLimits.getValue(SearchSection.LAUNCHER))
        assertTrue(results.all { it.section == SearchSection.LAUNCHER })
    }
}

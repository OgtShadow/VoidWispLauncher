package com.ogtshadow.voidwisplauncher.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Dostawca liczący wywołania. Zwraca pustą listę — scalanie niepustych wyników pokrywają
 * `SearchSectionLimitsTest` i `LauncherActionsTest` (akcje launchera da się zbudować w JVM,
 * `LauncherApp` nie).
 */
private class CountingProvider(
    override val section: SearchSection,
    override val isSlow: Boolean = false
) : SearchProvider {
    var calls = 0
        private set

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        calls++
        return emptyList()
    }
}

private class FixedProvider(
    override val section: SearchSection,
    private val isGuess: Boolean
) : SearchProvider {
    override suspend fun search(query: SearchQuery) = listOf(
        SearchResult(
            id = section.name,
            title = section.name,
            subtitle = null,
            section = section,
            payload = SearchResultPayload.LauncherAction(LauncherActionId.SETTINGS),
            isGuess = isGuess
        )
    )
}

class SearchProviderRegistryTest {
    @Test
    fun guessesAreShownOnlyWhenNothingIsCertain() = runBlocking {
        val guess = FixedProvider(SearchSection.APPS, isGuess = true)
        val certain = FixedProvider(SearchSection.LAUNCHER, isGuess = false)
        val query = SearchQuery.of("pogodna")

        assertEquals(listOf("LAUNCHER"), SearchProviderRegistry(listOf(guess, certain)).search(query).map { it.id })
        assertEquals(listOf("APPS"), SearchProviderRegistry(listOf(guess)).search(query).map { it.id })
    }

    @Test
    fun blankQueryDoesNotReachProviders() = runBlocking {
        val provider = CountingProvider(SearchSection.APPS)
        val registry = SearchProviderRegistry(listOf(provider))

        val results = registry.search(SearchQuery.of("   "))

        assertTrue(results.isEmpty())
        assertEquals(0, provider.calls)
    }

    @Test
    fun queryOfPunctuationOnlyIsTreatedAsBlank() = runBlocking {
        val provider = CountingProvider(SearchSection.APPS)
        val registry = SearchProviderRegistry(listOf(provider))

        registry.search(SearchQuery.of(""))

        assertEquals(0, provider.calls)
    }

    @Test
    fun everyProviderIsAskedOnce() = runBlocking {
        val apps = CountingProvider(SearchSection.APPS)
        val actions = CountingProvider(SearchSection.ACTIONS)
        val registry = SearchProviderRegistry(listOf(apps, actions))

        registry.search(SearchQuery.of("gmail"))

        assertEquals(1, apps.calls)
        assertEquals(1, actions.calls)
    }

    @Test
    fun fastProvidersMeanNoDebounce() {
        val registry = SearchProviderRegistry(listOf(CountingProvider(SearchSection.APPS)))

        assertEquals(0L, registry.debounceMillis)
    }

    @Test
    fun oneSlowProviderTurnsDebounceOn() {
        val registry = SearchProviderRegistry(
            listOf(
                CountingProvider(SearchSection.APPS),
                CountingProvider(SearchSection.ACTIONS, isSlow = true)
            )
        )

        assertEquals(
            SearchProviderRegistry.SLOW_PROVIDER_DEBOUNCE_MILLIS,
            registry.debounceMillis
        )
    }
}

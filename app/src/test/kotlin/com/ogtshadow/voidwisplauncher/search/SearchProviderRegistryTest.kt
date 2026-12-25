package com.ogtshadow.voidwisplauncher.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Dostawca liczący wywołania. Zwraca pustą listę, bo [SearchResultPayload] opisuje dziś wyłącznie
 * aplikację, a `LauncherApp` nie da się zbudować w teście JVM — scalanie niepustych wyników
 * pokrywa `SearchSectionLimitsTest`.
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

class SearchProviderRegistryTest {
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

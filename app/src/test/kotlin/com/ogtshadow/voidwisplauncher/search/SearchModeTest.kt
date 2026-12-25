package com.ogtshadow.voidwisplauncher.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchModeTest {
    @Test
    fun prefixSelectsModeAndIsRemoved() {
        assertEquals(ParsedSearch(SearchMode.CONTACTS, "jan"), parseSearch("@jan"))
        assertEquals(ParsedSearch(SearchMode.LAUNCHER, " tapeta"), parseSearch("  > tapeta"))
        assertEquals(ParsedSearch(SearchMode.CALCULATOR, "=100-200"), parseSearch("=100-200"))
        assertEquals("tapeta", SearchQuery.of("> Tapeta").normalized)
    }

    @Test
    fun prefixInsideTextIsOrdinaryText() {
        assertEquals(ParsedSearch(SearchMode.ALL, "jan@poczta.pl"), parseSearch("jan@poczta.pl"))
        assertEquals(ParsedSearch(SearchMode.ALL, ""), parseSearch(""))
    }

    @Test
    fun barePrefixIsAlreadyAQuery() {
        assertFalse(SearchQuery.of(">").isBlank)
        assertTrue(SearchQuery.of("  ").isBlank)
    }

    @Test
    fun launcherModeListsEverythingAndIgnoresLimits() = runBlocking {
        val registry = SearchProviderRegistry(
            listOf(AnswerSearchProvider(), LauncherActionSearchProvider(titleOf = { it.name }))
        )

        assertEquals(LauncherActionId.entries.size, registry.search(SearchQuery.of(">")).size)
        assertTrue(registry.search(SearchQuery.of(">2+2")).isEmpty())
        assertEquals(1, registry.search(SearchQuery.of("=600-100-200")).size)
        // Jedna litera wystarcza dopiero po prefiksie.
        assertTrue(registry.search(SearchQuery.of("t")).isEmpty())
        assertTrue(registry.search(SearchQuery.of(">t")).isNotEmpty())
    }
}

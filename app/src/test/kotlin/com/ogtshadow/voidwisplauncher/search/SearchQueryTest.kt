package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQueryTest {
    @Test
    fun keepsRawTextExactlyAsTyped() {
        val query = SearchQuery.of("  Łódź  ")

        assertEquals("  Łódź  ", query.raw)
    }

    @Test
    fun normalizesDiacriticsAndCase() {
        val query = SearchQuery.of("Łódź")

        assertEquals("lodz", query.normalized)
    }

    @Test
    fun trimsBeforeNormalizing() {
        val query = SearchQuery.of("  Gmail  ")

        assertEquals("gmail", query.normalized)
    }

    @Test
    fun whitespaceOnlyQueryIsBlank() {
        assertTrue(SearchQuery.of("   ").isBlank)
    }

    @Test
    fun emptyQueryIsBlank() {
        assertTrue(SearchQuery.of("").isBlank)
    }

    @Test
    fun queryWithContentIsNotBlank() {
        assertFalse(SearchQuery.of("a").isBlank)
    }
}

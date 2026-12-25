package com.ogtshadow.voidwisplauncher.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerSearchProviderTest {
    private val provider = AnswerSearchProvider()

    private fun search(raw: String) = runBlocking { provider.search(SearchQuery.of(raw)) }

    @Test
    fun calculationIsShownGroupedAndCopiedPlain() {
        val result = search("1000*2").single()

        assertEquals("= 2\u00A0000", result.title)
        assertEquals(SearchResultPayload.Answer("2000"), result.payload)
        assertEquals(SearchSection.ANSWERS, result.section)
    }

    @Test
    fun ordinaryQueriesHaveNoAnswer() {
        assertTrue(search("gmail").isEmpty())
        assertTrue(search("600100200").isEmpty())
        assertFalse(provider.isSlow)
    }

    @Test
    fun answerStandsClosestToTheField() {
        assertEquals(SearchSection.ANSWERS, SearchSection.entries.first())
    }
}

package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHistoryTest {
    @Test
    fun newestEntryComesFirstWithoutDuplicates() {
        val history = emptyList<String>()
            .withHistoryEntry("pogoda łódź")
            .withHistoryEntry("  kino ")
            .withHistoryEntry("Pogoda Lodz")

        assertEquals(listOf("Pogoda Lodz", "kino"), history)
        assertEquals(history, history.withHistoryEntry("   "))
    }

    @Test
    fun clipboardTextBecomesASingleLineQuery() {
        assertEquals("ul. Długa 5 Kraków", queryFromClipboard("  ul. Długa 5\n\nKraków "))
        assertEquals(200, queryFromClipboard("a".repeat(5000))?.length)
        assertEquals(null, queryFromClipboard(" \n "))
    }

    @Test
    fun historyIsLimited() {
        val history = (1..20).fold(emptyList<String>()) { list, index -> list.withHistoryEntry("q$index") }

        assertEquals(10, history.size)
        assertEquals("q20", history.first())
    }

    @Test
    fun historySurvivesEncodingAndBrokenDataIsEmpty() {
        val history = listOf("a \"b\"", "żółć")

        assertEquals(history, decodeSearchHistory(encodeSearchHistory(history)))
        assertTrue(decodeSearchHistory(null).isEmpty())
        assertTrue(decodeSearchHistory("nope").isEmpty())
    }
}

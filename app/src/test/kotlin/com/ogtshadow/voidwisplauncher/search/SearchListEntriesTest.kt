package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchListEntriesTest {
    /** `LauncherApp` nie da się zbudować w JVM, więc sekcja wyniku jest niezależna od ładunku. */
    private fun result(id: String, section: SearchSection) = SearchResult(
        id = id,
        title = id,
        subtitle = null,
        section = section,
        payload = SearchResultPayload.LauncherAction(LauncherActionId.SETTINGS)
    )

    private val twoSections = listOf(
        result("a1", SearchSection.APPS),
        result("a2", SearchSection.APPS),
        result("l1", SearchSection.LAUNCHER)
    )

    @Test
    fun headersFollowTheRowsOfTheirSection() {
        val entries = searchListEntries(twoSections, showHeaders = true)

        assertEquals(
            listOf("a1", "a2", "section:APPS", "l1", "section:LAUNCHER"),
            entries.map(SearchListEntry::key)
        )
    }

    @Test
    fun noHeadersWhenDisabled() {
        val entries = searchListEntries(twoSections, showHeaders = false)

        assertEquals(listOf("a1", "a2", "l1"), entries.map(SearchListEntry::key))
    }

    @Test
    fun emptyResultsGiveNoEntriesAndNoPositions() {
        val entries = searchListEntries(emptyList(), showHeaders = true)

        assertTrue(entries.isEmpty())
        assertTrue(searchSectionPositions(entries).isEmpty())
        assertNull(activeSearchSection(0, emptyList()))
    }

    @Test
    fun positionsPointAtTheFirstRowOfEachSection() {
        val withHeaders = searchSectionPositions(searchListEntries(twoSections, showHeaders = true))
        val withoutHeaders = searchSectionPositions(searchListEntries(twoSections, showHeaders = false))

        assertEquals(
            listOf(
                SearchSectionPosition(SearchSection.APPS, 0),
                SearchSectionPosition(SearchSection.LAUNCHER, 3)
            ),
            withHeaders
        )
        assertEquals(
            listOf(
                SearchSectionPosition(SearchSection.APPS, 0),
                SearchSectionPosition(SearchSection.LAUNCHER, 2)
            ),
            withoutHeaders
        )
    }

    @Test
    fun activeSectionFollowsFirstVisibleItem() {
        val positions = searchSectionPositions(searchListEntries(twoSections, showHeaders = true))

        assertEquals(SearchSection.APPS, activeSearchSection(0, positions))
        assertEquals(SearchSection.APPS, activeSearchSection(1, positions))
        // Nagłówek „Aplikacje" stoi nad wierszami aplikacji, więc należy jeszcze do nich.
        assertEquals(SearchSection.APPS, activeSearchSection(2, positions))
        assertEquals(SearchSection.LAUNCHER, activeSearchSection(3, positions))
        assertEquals(SearchSection.LAUNCHER, activeSearchSection(99, positions))
    }

    @Test
    fun threeSectionsKeepRegistryOrder() {
        val results = twoSections + result("x1", SearchSection.ACTIONS)

        val positions = searchSectionPositions(searchListEntries(results, showHeaders = true))

        assertEquals(
            listOf(SearchSection.APPS, SearchSection.LAUNCHER, SearchSection.ACTIONS),
            positions.map(SearchSectionPosition::section)
        )
        assertEquals(5, positions.last().itemIndex)
    }

    @Test
    fun railIndexCountsFromTheBottomAndIgnoresEmptySpace() {
        assertEquals(0, categoryRailIndexAt(y = 390f, railHeight = 400f, itemCount = 3, preferredItemHeight = 48f))
        assertEquals(2, categoryRailIndexAt(y = 260f, railHeight = 400f, itemCount = 3, preferredItemHeight = 48f))
        assertEquals(null, categoryRailIndexAt(y = 100f, railHeight = 400f, itemCount = 3, preferredItemHeight = 48f))
    }

    @Test
    fun railItemsShareHeightWhenTheyDoNotFit() {
        // Sześć ikon na 180: po 30 zamiast 48.
        assertEquals(0, categoryRailIndexAt(y = 175f, railHeight = 180f, itemCount = 6, preferredItemHeight = 48f))
        assertEquals(1, categoryRailIndexAt(y = 145f, railHeight = 180f, itemCount = 6, preferredItemHeight = 48f))
        assertEquals(5, categoryRailIndexAt(y = 5f, railHeight = 180f, itemCount = 6, preferredItemHeight = 48f))
    }
}

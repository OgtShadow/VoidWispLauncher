package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private data class FakeResult(val label: String, val section: SearchSection)

class SearchSectionLimitsTest {
    @Test
    fun ordersSectionsByDeclarationOrder() {
        val results = listOf(
            FakeResult("akcja", SearchSection.ACTIONS),
            FakeResult("aplikacja", SearchSection.APPS)
        )

        val limited = limitResultsPerSection(results, FakeResult::section, emptyMap())

        assertEquals(listOf("aplikacja", "akcja"), limited.map(FakeResult::label))
    }

    @Test
    fun keepsProviderOrderInsideSection() {
        val results = listOf(
            FakeResult("pierwsza", SearchSection.APPS),
            FakeResult("druga", SearchSection.APPS),
            FakeResult("trzecia", SearchSection.APPS)
        )

        val limited = limitResultsPerSection(results, FakeResult::section, emptyMap())

        assertEquals(listOf("pierwsza", "druga", "trzecia"), limited.map(FakeResult::label))
    }

    @Test
    fun appliesLimitPerSectionIndependently() {
        val results = listOf(
            FakeResult("a1", SearchSection.APPS),
            FakeResult("a2", SearchSection.APPS),
            FakeResult("a3", SearchSection.APPS),
            FakeResult("k1", SearchSection.ACTIONS),
            FakeResult("k2", SearchSection.ACTIONS)
        )

        val limited = limitResultsPerSection(
            results = results,
            sectionOf = FakeResult::section,
            limits = mapOf(SearchSection.APPS to 2, SearchSection.ACTIONS to 1)
        )

        assertEquals(listOf("a1", "a2", "k1"), limited.map(FakeResult::label))
    }

    @Test
    fun sectionWithoutLimitIsNotTruncated() {
        val results = List(50) { index -> FakeResult("a$index", SearchSection.APPS) }

        val limited = limitResultsPerSection(results, FakeResult::section, emptyMap())

        assertEquals(50, limited.size)
    }

    @Test
    fun defaultLimitsLeaveAppsUntouched() {
        val results = List(30) { index -> FakeResult("a$index", SearchSection.APPS) }

        val limited = limitResultsPerSection(results, FakeResult::section)

        assertEquals(30, limited.size)
    }

    @Test
    fun zeroLimitRemovesSectionCompletely() {
        val results = listOf(
            FakeResult("a1", SearchSection.APPS),
            FakeResult("k1", SearchSection.ACTIONS)
        )

        val limited = limitResultsPerSection(
            results = results,
            sectionOf = FakeResult::section,
            limits = mapOf(SearchSection.ACTIONS to 0)
        )

        assertEquals(listOf("a1"), limited.map(FakeResult::label))
    }

    @Test
    fun emptyInputStaysEmpty() {
        val limited = limitResultsPerSection(
            results = emptyList<FakeResult>(),
            sectionOf = FakeResult::section
        )

        assertTrue(limited.isEmpty())
    }

    @Test
    fun headersAreHiddenForSingleSection() {
        val results = listOf(
            FakeResult("a1", SearchSection.APPS),
            FakeResult("a2", SearchSection.APPS)
        )

        assertFalse(shouldShowSectionHeaders(results, FakeResult::section))
    }

    @Test
    fun headersAppearOnlyWhenSectionsDiffer() {
        val results = listOf(
            FakeResult("a1", SearchSection.APPS),
            FakeResult("k1", SearchSection.ACTIONS)
        )

        assertTrue(shouldShowSectionHeaders(results, FakeResult::section))
    }

    @Test
    fun headersAreHiddenForEmptyResults() {
        assertFalse(shouldShowSectionHeaders(emptyList<FakeResult>(), FakeResult::section))
    }
}

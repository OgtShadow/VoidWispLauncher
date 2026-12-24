package com.ogtshadow.voidwisplauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchTest {
    private data class App(val label: String)

    @Test
    fun filtersPolishDiacriticsAndCase() {
        val apps = listOf(App("Łódź"), App("Notatki"), App("Lupa"))

        assertEquals(listOf(App("Łódź")), filterLauncherApps(apps, "  LODZ  ") { it.label })
        assertEquals(listOf(App("Lupa")), filterLauncherApps(apps, "LU") { it.label })
    }

    @Test
    fun blankQueryReturnsTheOriginalList() {
        val apps = listOf(App("Aplikacja"))

        val result = filterLauncherApps(apps, "  ") { it.label }

        assertEquals(apps, result)
    }

    @Test
    fun hiddenAppsRequireTwoSearchCharacters() {
        assertEquals(false, includeHiddenAppsForSearchQuery("x"))
        assertEquals(false, includeHiddenAppsForSearchQuery(" "))
        assertEquals(true, includeHiddenAppsForSearchQuery("xy"))
    }

    @Test
    fun searchResultsPreferStartsThenContainsAlphabetically() {
        val apps = listOf(
            App("Mój sklep"),
            App("Alpha shop"),
            App("Shop"),
            App("Shopping"),
            App("Alpha")
        )

        val result = sortLauncherSearchResults(
            apps = apps,
            normalizedQuery = "shop",
            labelOf = App::label
        )

        assertEquals(
            listOf("Shop", "Shopping", "Alpha shop"),
            result.map(App::label)
        )
    }

    @Test
    fun tagsMatchNormalizedSearchQuery() {
        assertEquals(
            true,
            appTagsMatchQuery(listOf("Bankowość", "Finanse"), "bank")
        )
        assertEquals(
            true,
            appTagsMatchQuery(listOf("Łódź"), "lodz")
        )
        assertEquals(
            false,
            appTagsMatchQuery(listOf("Muzyka"), "bank")
        )
    }
}

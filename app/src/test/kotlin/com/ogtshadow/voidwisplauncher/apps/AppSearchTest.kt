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
    fun wordPrefixMatchesAnyWordOfTheName() {
        assertEquals(AppSearchMatch.WORD_PREFIX, appSearchMatch("google maps", "maps"))
        assertEquals(AppSearchMatch.WORD_PREFIX, appSearchMatch("google maps", "ma"))
        assertEquals(AppSearchMatch.WORD_PREFIX, appSearchMatch("wi-fi analyzer", "fi"))
        assertEquals(AppSearchMatch.WORD_PREFIX, appSearchMatch("moje google maps", "go ma"))
        assertEquals(null, appSearchMatch("google maps", "maps go"))
    }

    @Test
    fun prefixOfTheWholeNameBeatsWordPrefix() {
        assertEquals(AppSearchMatch.PREFIX, appSearchMatch("google maps", "google m"))
    }

    @Test
    fun initialsMatchMultiWordNames() {
        assertEquals(AppSearchMatch.INITIALS, appSearchMatch("sklep play", "sp"))
        assertEquals(AppSearchMatch.INITIALS, appSearchMatch("google maps", "gm"))
        assertEquals(AppSearchMatch.INITIALS, appSearchMatch("microsoft office mobile", "mo m"))
        // Jedna litera to nie skrót — inaczej pasowałaby połowa listy.
        assertEquals(null, appSearchMatch("sklep play", "x"))
    }

    @Test
    fun abbreviationMatchesLettersInOrderOfTheFirstWord() {
        assertEquals(AppSearchMatch.ABBREVIATION, appSearchMatch("gmail", "gml"))
        assertEquals(AppSearchMatch.ABBREVIATION, appSearchMatch("kalkulator", "klk"))
        assertEquals(null, appSearchMatch("gmail", "mg"))
        assertEquals(null, appSearchMatch("gmail", "ag"))
        // Skrót dotyczy tylko pierwszego słowa.
        assertEquals(null, appSearchMatch("moje kalkulator", "klk"))
    }

    @Test
    fun containsStaysBetweenInitialsAndAbbreviation() {
        assertEquals(AppSearchMatch.CONTAINS, appSearchMatch("gmail", "mail"))
        assertEquals(null, appSearchMatch("gmail", "lia"))
    }

    @Test
    fun resultsAreOrderedByMatchQuality() {
        val apps = listOf(
            App("Kalkulator"),
            App("Pikle"),
            App("Karta Lojalnościowa"),
            App("Moje klucze"),
            App("Klub"),
            App("Notatki")
        )

        val result = sortLauncherSearchResults(apps, "kl", App::label)

        assertEquals(
            listOf("Klub", "Moje klucze", "Karta Lojalnościowa", "Pikle", "Kalkulator"),
            result.map(App::label)
        )
    }

    @Test
    fun rejectedMatchesAreDropped() {
        val apps = listOf(App("Kalkulator"), App("Klub"))

        val result = sortLauncherSearchResults(
            apps = apps,
            normalizedQuery = "kl",
            labelOf = App::label,
            acceptMatch = { _, match -> match != AppSearchMatch.ABBREVIATION }
        )

        assertEquals(listOf("Klub"), result.map(App::label))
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

package com.ogtshadow.voidwisplauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchTest {
    @Test
    fun aliasIsOfferedOnlyForNameLikeQueries() {
        assertEquals("bank domowy", aliasFromQuery("  bank,  domowy "))
        assertEquals("x2", aliasFromQuery("x2"))
        assertEquals(null, aliasFromQuery("x"))
        assertEquals(null, aliasFromQuery("123"))
        assertEquals(null, aliasFromQuery("a".repeat(31)))
    }

    @Test
    fun hiddenAppsRequireTwoSearchCharacters() {
        assertEquals(false, includeHiddenAppsForSearchQuery("x"))
        assertEquals(false, includeHiddenAppsForSearchQuery(" "))
        assertEquals(true, includeHiddenAppsForSearchQuery("xy"))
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
}

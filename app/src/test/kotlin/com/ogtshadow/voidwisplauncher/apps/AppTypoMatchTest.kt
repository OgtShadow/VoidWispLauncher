package com.ogtshadow.voidwisplauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppTypoMatchTest {
    private fun distance(label: String, query: String) =
        appTypoDistance(searchWords(normalizeAppSearchText(label)), searchWords(query))

    @Test
    fun forgivesTypicalTypos() {
        assertEquals(1, distance("Messenger", "mesenger"))
        assertEquals(1, distance("Kalkulator", "kalkulatro"))
        assertEquals(1, distance("Spotify", "sptify"))
        assertEquals(1, distance("YouTube", "youtuve"))
        assertEquals(2, distance("Messenger", "mesengre"))
    }

    @Test
    fun unfinishedNameWithATypoStillMatches() {
        assertEquals(1, distance("Messenger", "mesen"))
        assertEquals(1, distance("Google Maps", "google mpas"))
    }

    @Test
    fun shortWordsAndNumbersMustBeExact() {
        assertNull(distance("Mapy", "nap"))
        assertNull(distance("2048", "2045"))
        assertNull(distance("Spotify", "netflix"))
        assertNull(distance("Kalendarz", "kwpendatz"))
        assertNull(distance("Mapy", ""))
    }

    @Test
    fun distanceIsMeasuredToAnyPrefix() {
        assertEquals(0, prefixDistance("mes", "messenger"))
        assertEquals(1, prefixDistance("ab", "ba"))
        assertEquals(3, prefixDistance("abc", ""))
    }

    @Test
    fun indexOrdersByDistanceAndSkipsHidden() {
        val index = AppSearchIndex(
            listOf("Kalendarz", "Kalkulator", "Kalkulatorek", "Kalkulatro 2").map {
                AppSearchEntry(it, it, it, emptyList(), isHidden = it == "Kalkulatorek")
            }
        )

        assertEquals(listOf("Kalkulatro 2", "Kalkulator"), index.searchWithTypos("kalkulatro"))
    }
}

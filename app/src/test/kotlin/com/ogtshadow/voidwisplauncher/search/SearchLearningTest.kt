package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchLearningTest {
    private fun learned(vararg choices: Pair<String, String>): List<LearnedChoice> =
        choices.foldIndexed(emptyList()) { time, learned, (query, app) ->
            learned.withChoice(query, app, time.toLong())
        }

    @Test
    fun appIsPromotedAfterTwoChoices() {
        assertTrue(learned("ga" to "gmail").preferredApps("ga").isEmpty())
        assertEquals(listOf("gmail"), learned("ga" to "gmail", "ga" to "gmail").preferredApps("ga"))
    }

    @Test
    fun longerQueriesTeachShorterOnesButNotTheOtherWay() {
        val learned = learned("ga" to "gmail", "ga" to "gmail")

        assertEquals(listOf("gmail"), learned.preferredApps("g"))
        assertTrue(learned.preferredApps("gal").isEmpty())
        assertTrue(learned.preferredApps("").isEmpty())
    }

    @Test
    fun exactQueryBeatsLongerOnes() {
        val learned = learned(
            "ga" to "gmail", "ga" to "gmail", "ga" to "gmail", "g" to "google", "g" to "google"
        )

        assertEquals(listOf("google", "gmail"), learned.preferredApps("g"))
    }

    @Test
    fun tieGoesToTheMostRecentChoice() {
        val learned = learned("m" to "maps", "m" to "maps", "m" to "messenger", "m" to "messenger")

        assertEquals(listOf("messenger", "maps"), learned.preferredApps("m"))
    }

    @Test
    fun oldHabitCanBeReplaced() {
        val old = List(50) { "m" to "maps" }
        val new = List(5) { "m" to "messenger" }

        assertEquals("messenger", learned(*(old + new).toTypedArray()).preferredApps("m").first())
    }

    @Test
    fun onlyTheMostRecentPairsAreKept() {
        val learned = learned(*List(300) { "q$it" to "app" }.toTypedArray())

        assertEquals(200, learned.size)
        assertEquals("q299", learned.first().query)
        assertTrue(emptyList<LearnedChoice>().withChoice("a".repeat(41), "app", 0).isEmpty())
    }

    @Test
    fun promotionOnlyReordersResults() {
        val results = listOf("a", "b", "c")

        assertEquals(listOf("c", "a", "b"), results.promoted(listOf("c", "missing")) { it })
        assertEquals(results, results.promoted(emptyList()) { it })
    }

    @Test
    fun choicesSurviveEncodingAndBrokenDataIsEmpty() {
        val learned = learned("ł" to "app/.Main@0", "x" to "y")

        assertEquals(learned, decodeLearnedChoices(encodeLearnedChoices(learned)))
        assertTrue(decodeLearnedChoices(null).isEmpty())
        assertTrue(decodeLearnedChoices("{broken").isEmpty())
        assertTrue(decodeLearnedChoices("[{}]").isEmpty())
    }
}

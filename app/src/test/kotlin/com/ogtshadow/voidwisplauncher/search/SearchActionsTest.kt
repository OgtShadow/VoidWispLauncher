package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchActionsTest {
    @Test
    fun blankQueryHasNoActions() {
        assertTrue(searchActionsFor("").isEmpty())
        assertTrue(searchActionsFor("   ").isEmpty())
    }

    @Test
    fun actionsKeepTheOrderShownOnTheBar() {
        val actions = searchActionsFor("gmail").map(SearchActionItem::id)

        assertEquals(
            listOf(
                SearchActionId.AI,
                SearchActionId.GOOGLE,
                SearchActionId.PLAY_STORE,
                SearchActionId.SHARE
            ),
            actions
        )
    }

    @Test
    fun everyActionCarriesALabel() {
        val actions = searchActionsFor("gmail")

        assertTrue(actions.all { it.labelResource != 0 })
    }

    @Test
    fun actionIdsAreUnique() {
        val actions = searchActionsFor("gmail")

        assertEquals(actions.size, actions.map(SearchActionItem::id).distinct().size)
    }
}

package com.ogtshadow.voidwisplauncher.home

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchCollapseTest {
    private val collapse = SearchCollapse()

    private fun step(keyboard: Boolean, focused: Boolean = true) =
        collapse.update(keyboardVisible = keyboard, windowFocused = focused)

    @Test
    fun hidingKeyboardClearsOnce() {
        assertEquals(SearchCollapseStep.KEEP, step(keyboard = true))
        assertEquals(SearchCollapseStep.CLEAR, step(keyboard = false))
        collapse.onCleared()
        assertEquals(SearchCollapseStep.KEEP, step(keyboard = false))
    }

    @Test
    fun physicalKeyboardNeverClears() {
        assertEquals(SearchCollapseStep.KEEP, step(keyboard = false))
        assertEquals(SearchCollapseStep.KEEP, step(keyboard = false, focused = false))
        assertEquals(SearchCollapseStep.KEEP, step(keyboard = false))
    }

    @Test
    fun windowAboveSearchKeepsTextUntilItCloses() {
        step(keyboard = true)
        assertEquals(SearchCollapseStep.KEEP, step(keyboard = true, focused = false))
        assertEquals(SearchCollapseStep.KEEP, step(keyboard = false, focused = false))
        assertEquals(SearchCollapseStep.CLEAR_IF_STILL_HIDDEN, step(keyboard = false))
    }

    @Test
    fun keyboardBroughtBackAfterWindowKeepsText() {
        step(keyboard = true)
        step(keyboard = false, focused = false)
        step(keyboard = false)

        assertEquals(SearchCollapseStep.KEEP, step(keyboard = true))
        assertEquals(SearchCollapseStep.CLEAR, step(keyboard = false))
    }
}

package com.ogtshadow.voidwisplauncher.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchFieldSyncTest {
    @Test
    fun lateEchoOfTypedTextDoesNotTakeLettersBack() {
        val sync = SearchFieldSync("")
        sync.onTyped("a")
        sync.onTyped("ab")

        assertNull(sync.replacementFor("a", fieldText = "ab"))
        assertNull(sync.replacementFor("ab", fieldText = "ab"))
    }

    @Test
    fun skippedEchoesAreForgotten() {
        val sync = SearchFieldSync("")
        sync.onTyped("a")
        sync.onTyped("ab")
        assertNull(sync.replacementFor("ab", fieldText = "ab"))

        assertEquals("a", sync.replacementFor("a", fieldText = "ab"))
    }

    @Test
    fun textFromOutsideReplacesTheField() {
        val sync = SearchFieldSync("")
        sync.onTyped("gma")
        assertNull(sync.replacementFor("gma", fieldText = "gma"))

        assertEquals("", sync.replacementFor("", fieldText = "gma"))
        assertEquals("!w ", sync.replacementFor("!w ", fieldText = ""))
    }

    @Test
    fun typingAndDeletingBetweenFramesLeavesNoTrace() {
        val sync = SearchFieldSync("")
        sync.onTyped("a")
        sync.onTyped("")
        assertNull(sync.replacementFor("", fieldText = ""))

        assertEquals("a", sync.replacementFor("a", fieldText = ""))
    }
}

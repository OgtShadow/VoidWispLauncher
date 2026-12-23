package com.ogtshadow.voidwisplauncher.home

import org.junit.Assert.assertEquals
import org.junit.Test

class AppWindowScrollTest {
    @Test
    fun `scrolling up expands the window but never beyond its range`() {
        assertEquals(40f, appWindowExpansionAfterScroll(10f, 100f, -30f, false), 0f)
        assertEquals(100f, appWindowExpansionAfterScroll(80f, 100f, -30f, false), 0f)
    }

    @Test
    fun `scrolling down keeps the window expanded while the list can scroll backward`() {
        assertEquals(100f, appWindowExpansionAfterScroll(100f, 100f, 30f, true), 0f)
    }

    @Test
    fun `scrolling down at the top restores the window without going below zero`() {
        assertEquals(60f, appWindowExpansionAfterScroll(100f, 100f, 40f, false), 0f)
        assertEquals(0f, appWindowExpansionAfterScroll(20f, 100f, 40f, false), 0f)
    }

    @Test
    fun `expansion is clamped when the available height shrinks`() {
        assertEquals(50f, appWindowExpansionAfterScroll(100f, 50f, 0f, false), 0f)
    }
}

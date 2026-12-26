package com.ogtshadow.voidwisplauncher.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventsPanelTest {
    @Test
    fun dragFollowsTheFingerWithinThePanel() {
        assertEquals(0.5f, eventsPanelProgressAfterDrag(0f, 100f, 200f), 0f)
        assertEquals(1f, eventsPanelProgressAfterDrag(0.5f, 500f, 200f), 0f)
        assertEquals(0f, eventsPanelProgressAfterDrag(0f, -50f, 200f), 0f)
        assertEquals(0.3f, eventsPanelProgressAfterDrag(0.3f, 50f, 0f), 0f)
    }

    @Test
    fun releaseFollowsTheMovementOrTheNearerSide() {
        assertTrue(eventsPanelOpensAfterDrag(0.1f, velocity = 300f, minimumVelocity = 100f))
        assertFalse(eventsPanelOpensAfterDrag(0.9f, velocity = -300f, minimumVelocity = 100f))
        assertTrue(eventsPanelOpensAfterDrag(0.6f, velocity = 20f, minimumVelocity = 100f))
        assertFalse(eventsPanelOpensAfterDrag(0.4f, velocity = 20f, minimumVelocity = 100f))
    }

    @Test
    fun eventsAreFullyVisibleBeforeTheEnd() {
        assertEquals(0f, eventsPanelContentAlpha(EVENTS_PANEL_SWITCH), 0f)
        assertEquals(1f, eventsPanelContentAlpha(0.7f), 0f)
        assertEquals(1f, eventsPanelContentAlpha(1f), 0f)
    }

    @Test
    fun openPanelMovesUpOnlyAsMuchAsItNeeds() {
        fun top(progress: Float, expandedHeight: Int) = eventsPanelTop(
            progress = progress,
            collapsedHeight = 160,
            expandedHeight = expandedHeight,
            center = 130,
            bottomLimit = 400,
            margin = 8
        )

        assertEquals(50, top(progress = 0f, expandedHeight = 380))
        assertEquals(50, top(progress = 1f, expandedHeight = 200))
        assertEquals(12, top(progress = 1f, expandedHeight = 380))
        assertEquals(31, top(progress = 0.5f, expandedHeight = 380))
        // Za wysoki panel zasłania górę listy, ale nie wychodzi poza ekran.
        assertEquals(8, top(progress = 1f, expandedHeight = 500))
    }
}

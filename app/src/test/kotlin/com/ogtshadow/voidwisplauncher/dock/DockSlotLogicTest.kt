package com.ogtshadow.voidwisplauncher.dock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DockSlotLogicTest {
    @Test
    fun addsAndSwapsAppsWithoutLosingTheDisplacedApp() {
        val slots = List(DOCK_SLOT_COUNT) { index ->
            when (index) {
                1 -> "mail"
                2 -> "camera"
                else -> null
            }
        }

        val added = checkNotNull(placeDockApp(slots, "chat", 0))
        val swapped = checkNotNull(placeDockApp(added, "mail", 2))

        assertEquals("chat", added[0])
        assertEquals("mail", swapped[2])
        assertEquals("camera", swapped[1])
    }

    @Test
    fun removesAppsAndReconcilesMissingOrDuplicateKeys() {
        val slots = MutableList<String?>(DOCK_SLOT_COUNT) { null }.apply {
            this[0] = "mail"
            this[1] = "mail"
            this[2] = "missing"
        }

        val removed = removeDockApp(slots, 0)
        val reconciled = reconcileDockSlots(slots, setOf("mail"))

        assertNull(removed?.get(0))
        assertEquals("mail", reconciled[0])
        assertNull(reconciled[1])
        assertNull(reconciled[2])
    }

    @Test
    fun loadsMissingAndStaleIconsOnlyOncePerKey() {
        val slots = listOf("mail", null, "camera", "chat", "mail") +
            List(DOCK_SLOT_COUNT - 5) { null }

        assertEquals(
            listOf("camera", "chat"),
            dockIconKeysToLoad(slots, loadedIconKeys = setOf("mail", "chat"), staleIconKeys = setOf("chat"))
        )
        assertEquals(
            emptyList<String>(),
            dockIconKeysToLoad(slots, loadedIconKeys = setOf("mail", "camera", "chat"), staleIconKeys = emptySet())
        )
    }
}

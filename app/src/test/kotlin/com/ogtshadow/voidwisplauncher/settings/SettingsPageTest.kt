package com.ogtshadow.voidwisplauncher.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsPageTest {
    @Test
    fun mainPageExitsSettings() {
        assertNull(SettingsPage.MAIN.parent())
    }

    @Test
    fun sectionsReturnToMainPage() {
        listOf(SettingsPage.APPS, SettingsPage.HOME, SettingsPage.APPEARANCE, SettingsPage.SEARCH).forEach {
            assertEquals(SettingsPage.MAIN, it.parent())
        }
    }

    @Test
    fun appSubpagesReturnToAppsSection() {
        listOf(
            SettingsPage.APP_DEFAULTS,
            SettingsPage.APP_TAGS,
            SettingsPage.APP_HIDDEN,
            SettingsPage.APP_USAGE
        ).forEach { assertEquals(SettingsPage.APPS, it.parent()) }
    }

    @Test
    fun searchEnginesReturnToSearchSection() {
        assertEquals(SettingsPage.SEARCH, SettingsPage.SEARCH_ENGINES.parent())
    }

    @Test
    fun everyPageEventuallyReachesExit() {
        SettingsPage.entries.forEach { start ->
            var page: SettingsPage? = start
            var steps = 0
            while (page != null) {
                page = page.parent()
                steps++
                check(steps <= SettingsPage.entries.size) { "Cycle from $start" }
            }
        }
    }
}

package com.ogtshadow.voidwisplauncher.apps

import com.ogtshadow.voidwisplauncher.search.SearchProviderRegistry
import com.ogtshadow.voidwisplauncher.search.SearchQuery
import com.ogtshadow.voidwisplauncher.search.SearchResultPayload
import com.ogtshadow.voidwisplauncher.search.SearchSection
import com.ogtshadow.voidwisplauncher.search.ShortcutSearchProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppShortcutSearchTest {
    private fun shortcut(
        app: String,
        vararg labels: String,
        isStatic: Boolean = true,
        rank: Int = 0,
        profile: Long = 0
    ) = AppShortcut("p.$app", "$app-${labels.first()}", profile, labels.toList(), isStatic, rank)

    private val labels = linkedMapOf(
        ProfilePackage("p.camera", 0) to "Aparat",
        ProfilePackage("p.chat", 0) to "Czat"
    )
    private val shortcuts = listOf(
        shortcut("chat", "Mama Kowalska", "Mama", isStatic = false, rank = 1),
        shortcut("chat", "Łukasz", isStatic = false, rank = 0),
        shortcut("chat", "Nowa rozmowa", rank = 5),
        shortcut("camera", "Zrób selfie", "Selfie"),
        shortcut("camera", "Nagraj film", rank = 1)
    )
    private val entries = appShortcutEntries(shortcuts, labels)

    private fun matching(raw: String) =
        filterAppShortcuts(entries, SearchQuery.of(raw).normalized).map { it.shortcut.labels.first() }

    @Test
    fun matchesTheShortcutName() {
        assertEquals(listOf("Zrób selfie"), matching("selfie"))
        assertEquals(listOf("Zrób selfie"), matching("zrob"))
        assertEquals(listOf("Mama Kowalska"), matching("mama"))
        assertEquals(listOf("Łukasz"), matching("luk"))
    }

    @Test
    fun wordsMayComeFromBothNames() {
        assertEquals(listOf("Zrób selfie"), matching("aparat selfie"))
        assertEquals(listOf("Zrób selfie"), matching("selfie aparat"))
        assertTrue(matching("aparat mama").isEmpty())
    }

    @Test
    fun appNameListsItsShortcutsInAppOrder() {
        assertEquals(listOf("Zrób selfie", "Nagraj film"), matching("aparat"))
        assertEquals(listOf("Nowa rozmowa", "Łukasz", "Mama Kowalska"), matching("czat"))
    }

    @Test
    fun shortcutNameBeatsAppName() {
        val both = appShortcutEntries(
            listOf(shortcut("camera", "Zrób selfie"), shortcut("chat", "Aparat")),
            labels
        )

        assertEquals(
            listOf("Aparat", "Zrób selfie"),
            filterAppShortcuts(both, "aparat").map { it.shortcut.labels.first() }
        )
    }

    @Test
    fun shortAndLooseQueriesAreIgnored() {
        listOf("", "se", "...", "elfie", "zs").forEach { assertTrue(it, matching(it).isEmpty()) }
    }

    @Test
    fun shortcutsOfMissingAppsAreDropped() {
        assertTrue(appShortcutEntries(shortcuts, emptyMap()).isEmpty())
        // Ta sama aplikacja w profilu służbowym to osobny wpis.
        assertTrue(appShortcutEntries(listOf(shortcut("chat", "Praca", profile = 10)), labels).isEmpty())
    }

    @Test
    fun providerNamesTheAppAndRespectsTheLimit() = runBlocking {
        val provider = ShortcutSearchProvider { entries }

        val result = provider.search(SearchQuery.of("selfie")).single()

        assertEquals("Zrób selfie", result.title)
        assertEquals("Aparat", result.subtitle)
        assertEquals(SearchResultPayload.Shortcut("p.camera", "camera-Zrób selfie", 0), result.payload)
        assertFalse(provider.isSlow)

        val many = appShortcutEntries(List(20) { shortcut("chat", "Rozmowa $it") }, labels)
        val limited = SearchProviderRegistry(listOf(ShortcutSearchProvider { many }))
            .search(SearchQuery.of("rozmowa"))
        assertEquals(15, limited.size)
        assertTrue(limited.all { it.section == SearchSection.SHORTCUTS })
    }

    /** Enter uruchamia pierwszy wynik: kontakt ma wygrać z rozmową o tej samej nazwie (`G1`). */
    @Test
    fun newSectionsStandAfterTheExistingOnes() {
        assertEquals(
            listOf(
                SearchSection.ANSWERS, SearchSection.APPS, SearchSection.CONTACTS, SearchSection.CALENDAR,
                SearchSection.LAUNCHER, SearchSection.SHORTCUTS, SearchSection.SETTINGS, SearchSection.ACTIONS
            ),
            SearchSection.entries
        )
    }
}

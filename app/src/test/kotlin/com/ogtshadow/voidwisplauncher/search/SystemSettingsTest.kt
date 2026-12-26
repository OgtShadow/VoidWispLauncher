package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.appCategoryKeywords
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemSettingsTest {
    private fun matching(raw: String) = systemSettingsMatching(SearchQuery.of(raw).normalized)

    private val provider = SystemSettingsSearchProvider(titleOf = { it.name }, isAvailable = { true })

    @Test
    fun namesAndSynonymsFindTheScreen() {
        mapOf(
            "wifi" to SystemSettingId.WIFI,
            "Wi-Fi" to SystemSettingId.WIFI,
            "bateria" to SystemSettingId.BATTERY,
            "głośność" to SystemSettingId.SOUND,
            "ciemny" to SystemSettingId.DISPLAY,
            "gps" to SystemSettingId.LOCATION,
            "nfc" to SystemSettingId.NFC,
            "hotspot" to SystemSettingId.NETWORK,
            "domyślne" to SystemSettingId.DEFAULT_APPS
        ).forEach { (query, setting) -> assertEquals(query, setting, matching(query).first()) }
    }

    @Test
    fun everyScreenIsFoundByEveryKeyword() {
        SystemSettingId.entries.forEach { setting ->
            setting.keywords.forEach { keyword ->
                assertTrue("${setting.name}: $keyword", setting in matching(keyword))
                assertEquals(keyword, SearchQuery.of(keyword).normalized)
            }
        }
    }

    @Test
    fun shortQueriesNeedThePrefix() {
        assertTrue(matching("wi").isEmpty())
        assertTrue(SystemSettingId.WIFI in systemSettingsMatching("w", onlyLauncher = true))
        assertEquals(SystemSettingId.entries, systemSettingsMatching("", onlyLauncher = true))
        assertTrue(systemSettingsMatching("").isEmpty())
    }

    /** Ustawienie to pewne trafienie i ukryłoby aplikacje znalezione po kategorii (`G5`). */
    @Test
    fun appCategoryWordsAreLeftToApps() {
        val categoryWords = (0..8).flatMap(::appCategoryKeywords)

        categoryWords.forEach { word ->
            assertTrue(word, matching(word).all { it == SystemSettingId.ACCESSIBILITY })
        }
    }

    @Test
    fun everyScreenIsDeclaredInTheManifest() {
        val declared = Regex("<action android:name=\"([^\"]+)\"")
            .findAll(File("src/main/AndroidManifest.xml").readText().substringBefore("</queries>"))
            .mapTo(HashSet()) { it.groupValues[1] }

        assertEquals(emptyList<String>(), SystemSettingId.entries.map { it.action } - declared)
    }

    @Test
    fun missingScreensAreHidden() = runBlocking {
        val withoutNfc = SystemSettingsSearchProvider(
            titleOf = { it.name },
            isAvailable = { it != SystemSettingId.NFC }
        )

        assertTrue(withoutNfc.search(SearchQuery.of("nfc")).isEmpty())
        val result = provider.search(SearchQuery.of("nfc")).single()
        assertEquals("setting:NFC", result.id)
        assertEquals(SearchResultPayload.SystemSetting(SystemSettingId.NFC), result.payload)
        assertFalse(provider.isSlow)
    }

    @Test
    fun launcherActionsStayBeforeSettings() = runBlocking {
        val registry = SearchProviderRegistry(
            listOf(provider, LauncherActionSearchProvider(titleOf = { it.name }))
        )

        val all = registry.search(SearchQuery.of(">"))
        assertEquals(LauncherActionId.entries.size + SystemSettingId.entries.size, all.size)
        assertEquals(SearchSection.LAUNCHER, all.first().section)
        assertEquals(SearchSection.SETTINGS, all.last().section)
        val screens = registry.search(SearchQuery.of("ekran")).count { it.section == SearchSection.SETTINGS }
        assertTrue(screens in 4..SECTION_RESULT_LIMIT)
    }
}

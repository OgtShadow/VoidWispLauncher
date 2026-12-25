package com.ogtshadow.voidwisplauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchIndexTest {
    /** Jak w aplikacji: lista wchodzi do indeksu ułożona alfabetycznie. */
    private fun index(
        vararg labels: String,
        hidden: Set<String> = emptySet(),
        tags: Map<String, List<String>> = emptyMap()
    ) = AppSearchIndex(
        sortLauncherApps(labels.toList(), { it }, { it }).map { label ->
            AppSearchEntry(label, label, label, tags[label].orEmpty(), label in hidden)
        }
    )

    private fun <T> AppSearchIndex<T>.find(raw: String) =
        search(normalizeAppSearchText(raw.trim()))

    @Test
    fun ignoresPolishDiacriticsAndCase() {
        val index = index("Łódź", "Notatki", "Lupa")

        assertEquals(listOf("Łódź"), index.find("  LODZ  "))
        assertEquals(listOf("Lupa"), index.find("LU"))
        assertEquals(emptyList<String>(), index.find("  "))
    }

    @Test
    fun betterMatchesComeFirstThenAlphabet() {
        assertEquals(
            listOf("Shop", "Shopping", "Alpha shop"),
            index("Mój sklep", "Alpha shop", "Shop", "Shopping", "Alpha").find("shop")
        )
        assertEquals(
            listOf("Klub", "Moje klucze", "Karta Lojalnościowa", "Pikle", "Kalkulator"),
            index("Kalkulator", "Pikle", "Karta Lojalnościowa", "Moje klucze", "Klub", "Notatki").find("kl")
        )
    }

    @Test
    fun hiddenAppsNeedTwoLettersAndMoreThanAnAbbreviation() {
        val index = index("Kalkulator", "Klub", hidden = setOf("Kalkulator"))

        assertEquals(listOf("Klub"), index.find("k"))
        assertEquals(listOf("Klub"), index.find("kl"))
        assertEquals(listOf("Kalkulator"), index.find("ka"))
    }

    @Test
    fun categoryMatchesComeLastAndSkipHiddenApps() {
        val index = AppSearchIndex(
            listOf("Chess", "Gry planszowe", "IKO", "Sekret").map { label ->
                AppSearchEntry(
                    app = label,
                    stableKey = label,
                    label = label,
                    tags = if (label == "IKO") listOf("gry") else emptyList(),
                    isHidden = label == "Sekret",
                    categoryKeywords = if (label == "IKO") emptyList() else appCategoryKeywords(
                        android.content.pm.ApplicationInfo.CATEGORY_GAME
                    )
                )
            }
        )

        assertEquals(listOf("Gry planszowe", "IKO", "Chess"), index.find("gry"))
        assertEquals(listOf("Gry planszowe", "IKO"), index.find("gr"))
    }

    @Test
    fun categoryKeywordsAreNormalized() {
        (-1..8).flatMap(::appCategoryKeywords).forEach { assertEquals(it, normalizeAppSearchText(it)) }
    }

    @Test
    fun tagMatchesFollowNameMatches() {
        val index = index(
            "Bankomat", "mObywatel", "IKO",
            tags = mapOf("IKO" to listOf("Bankowość"), "mObywatel" to listOf("Łódź"))
        )

        assertEquals(listOf("Bankomat", "IKO"), index.find("bank"))
        assertEquals(listOf("mObywatel"), index.find("lodz"))
        assertEquals(emptyList<String>(), index.find("muzyka"))
    }
}

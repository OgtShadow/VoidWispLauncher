package com.ogtshadow.voidwisplauncher.apps

import android.content.pm.ApplicationInfo

/**
 * Słowa, po których znajduje się aplikacje z kategorii zadeklarowanej w systemie (`U4`), już
 * znormalizowane. Wiele aplikacji nie podaje kategorii — wtedy zostają nazwa i tagi.
 */
fun appCategoryKeywords(category: Int): List<String> = when (category) {
    ApplicationInfo.CATEGORY_GAME -> listOf("gry", "gra", "games")
    ApplicationInfo.CATEGORY_AUDIO -> listOf("muzyka", "audio", "podcasty", "music")
    ApplicationInfo.CATEGORY_VIDEO -> listOf("filmy", "wideo", "video")
    ApplicationInfo.CATEGORY_IMAGE -> listOf("zdjecia", "galeria", "foto", "photos")
    ApplicationInfo.CATEGORY_SOCIAL -> listOf("spolecznosciowe", "social")
    ApplicationInfo.CATEGORY_NEWS -> listOf("wiadomosci", "newsy", "prasa", "news")
    ApplicationInfo.CATEGORY_MAPS -> listOf("mapy", "nawigacja", "maps")
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> listOf("praca", "biuro", "produktywnosc", "productivity")
    ApplicationInfo.CATEGORY_ACCESSIBILITY -> listOf("dostepnosc", "ulatwienia dostepu", "accessibility")
    else -> emptyList()
}

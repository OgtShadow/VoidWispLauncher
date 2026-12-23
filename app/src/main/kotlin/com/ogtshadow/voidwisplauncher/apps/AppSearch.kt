package com.ogtshadow.voidwisplauncher.apps

import java.text.Normalizer
import java.util.Locale

private val diacriticMarks = Regex("\\p{M}+")

fun normalizeAppSearchText(text: String): String {
    val expandedPolishL = text.replace('ł', 'l').replace('Ł', 'L')
    return Normalizer.normalize(expandedPolishL, Normalizer.Form.NFD)
        .replace(diacriticMarks, "")
        .lowercase(Locale.ROOT)
}

fun <T> filterLauncherApps(
    apps: List<T>,
    query: String,
    labelOf: (T) -> String
): List<T> {
    val normalizedQuery = normalizeAppSearchText(query.trim())
    if (normalizedQuery.isEmpty()) return apps

    return apps.filter { app ->
        normalizeAppSearchText(labelOf(app)).contains(normalizedQuery)
    }
}

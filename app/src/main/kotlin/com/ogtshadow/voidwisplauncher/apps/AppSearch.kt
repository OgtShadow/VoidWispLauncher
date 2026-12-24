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

fun filterLauncherAppSearch(
    apps: List<LauncherApp>,
    hiddenApps: List<LauncherApp>,
    query: String
): List<LauncherApp> {
    val normalizedQuery = normalizeAppSearchText(query.trim())
    if (normalizedQuery.isEmpty()) return apps
    val visibleApps = if (includeHiddenAppsForSearchQuery(query)) {
        apps
    } else {
        apps.filterNot { app -> hiddenApps.any { hidden -> hidden.stableKey == app.stableKey } }
    }
    return visibleApps.filter { app ->
        normalizeAppSearchText(app.label).contains(normalizedQuery)
    }.let { sortSearchLauncherApps(it, normalizedQuery) }
}

fun includeHiddenAppsForSearchQuery(query: String): Boolean =
    query.trim().length >= 2

private fun sortSearchLauncherApps(
    apps: List<LauncherApp>,
    normalizedQuery: String
): List<LauncherApp> {
    val startsWith = apps.filter { app ->
        normalizeAppSearchText(app.label).startsWith(normalizedQuery)
    }
    val contains = apps.filter { app ->
        !normalizeAppSearchText(app.label).startsWith(normalizedQuery)
    }
    return sortLauncherApps(startsWith, LauncherApp::label, LauncherApp::stableKey) +
        sortLauncherApps(contains, LauncherApp::label, LauncherApp::stableKey)
}

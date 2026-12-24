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
    }.let {
        sortLauncherSearchResults(
            apps = it,
            normalizedQuery = normalizedQuery,
            labelOf = LauncherApp::label,
            stableKeyOf = LauncherApp::stableKey
        )
    }
}

fun includeHiddenAppsForSearchQuery(query: String): Boolean =
    query.trim().length >= 2

fun <T> sortLauncherSearchResults(
    apps: List<T>,
    normalizedQuery: String,
    labelOf: (T) -> String,
    stableKeyOf: (T) -> String = labelOf
): List<T> {
    val matchingApps = apps.filter { app ->
        normalizeAppSearchText(labelOf(app)).contains(normalizedQuery)
    }
    val startsWith = matchingApps.filter { app ->
        normalizeAppSearchText(labelOf(app)).startsWith(normalizedQuery)
    }
    val contains = matchingApps.filter { app ->
        !normalizeAppSearchText(labelOf(app)).startsWith(normalizedQuery)
    }
    return sortLauncherApps(startsWith, labelOf, stableKeyOf) +
        sortLauncherApps(contains, labelOf, stableKeyOf)
}

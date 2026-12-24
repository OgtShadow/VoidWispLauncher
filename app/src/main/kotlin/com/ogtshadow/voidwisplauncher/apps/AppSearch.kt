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
    query: String,
    appTags: Map<String, List<String>> = emptyMap()
): List<LauncherApp> {
    val normalizedQuery = normalizeAppSearchText(query.trim())
    if (normalizedQuery.isEmpty()) return apps
    val visibleApps = if (includeHiddenAppsForSearchQuery(query)) {
        apps
    } else {
        apps.filterNot { app -> hiddenApps.any { hidden -> hidden.stableKey == app.stableKey } }
    }
    val nameMatches = visibleApps.filter { app ->
        normalizeAppSearchText(app.label).contains(normalizedQuery)
    }
    val tagMatches = visibleApps.filter { app ->
        nameMatches.none { nameMatch -> nameMatch.stableKey == app.stableKey } &&
            appTagsMatchQuery(appTags[app.stableKey].orEmpty(), query)
    }
    val sortedNameMatches = sortLauncherSearchResults(
        apps = nameMatches,
        normalizedQuery = normalizedQuery,
        labelOf = LauncherApp::label,
        stableKeyOf = LauncherApp::stableKey
    )
    val sortedTagMatches = sortLauncherApps(
        tagMatches,
        LauncherApp::label,
        LauncherApp::stableKey
    )
    return sortedNameMatches + sortedTagMatches
}

fun includeHiddenAppsForSearchQuery(query: String): Boolean =
    query.trim().length >= 2

fun appTagsMatchQuery(tags: List<String>, query: String): Boolean {
    val normalizedQuery = normalizeAppSearchText(query.trim())
    if (normalizedQuery.isEmpty()) return false
    return tags.any { tag ->
        normalizeAppSearchText(tag).contains(normalizedQuery)
    }
}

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

package com.ogtshadow.voidwisplauncher.apps

/**
 * Aplikacja przygotowana do wyszukiwania. Wszystko, co zależy tylko od nazwy i tagów, jest
 * policzone raz przy ładowaniu listy, a nie po każdym wpisanym znaku.
 */
class AppSearchEntry<T>(
    val app: T,
    val stableKey: String,
    label: String,
    tags: List<String>,
    val isHidden: Boolean,
    val categoryKeywords: List<String> = emptyList()
) {
    val normalizedLabel: String = normalizeAppSearchText(label)
    val labelWords: List<String> = searchWords(normalizedLabel)
    val normalizedTags: List<String> = tags.map(::normalizeAppSearchText)
}

/**
 * Wyszukiwanie aplikacji po nazwie i tagach.
 *
 * @param entries aplikacje **w kolejności alfabetycznej** — wyniki zachowują ją w obrębie jednego
 *   poziomu dopasowania, więc przy pisaniu niczego nie trzeba sortować.
 */
class AppSearchIndex<T>(private val entries: List<AppSearchEntry<T>> = emptyList()) {
    /** Najpierw trafienia w nazwę, poziomami [AppSearchMatch], potem w tagi, na końcu w kategorię. */
    fun search(normalizedQuery: String): List<T> {
        if (normalizedQuery.isEmpty()) return emptyList()
        val queryWords = searchWords(normalizedQuery)
        val includeHidden = includeHiddenAppsForSearchQuery(normalizedQuery)
        val byMatch = Array(AppSearchMatch.entries.size) { mutableListOf<T>() }
        val byTag = mutableListOf<T>()
        val byCategory = mutableListOf<T>()
        val searchCategories = normalizedQuery.length >= MIN_CATEGORY_QUERY_LENGTH
        for (entry in entries) {
            if (entry.isHidden && !includeHidden) continue
            val match = appSearchMatch(entry.normalizedLabel, entry.labelWords, normalizedQuery, queryWords)
            when {
                // Ukryta aplikacja ma się odnaleźć, gdy ktoś jej świadomie szuka — luźny skrót
                // z kilku liter to za mało, żeby ją odsłonić.
                match != null && !(entry.isHidden && match == AppSearchMatch.ABBREVIATION) ->
                    byMatch[match.ordinal] += entry.app
                entry.normalizedTags.any { it.contains(normalizedQuery) } -> byTag += entry.app
                searchCategories && !entry.isHidden &&
                    entry.categoryKeywords.any { it.startsWith(normalizedQuery) } ->
                    byCategory += entry.app
            }
        }
        return byMatch.flatMap { it } + byTag + byCategory
    }

    /** Aplikacje z nazwą podobną do zapytania, od najmniejszej liczby literówek. Bez ukrytych. */
    fun searchWithTypos(normalizedQuery: String): List<T> {
        val queryWords = searchWords(normalizedQuery)
        return entries
            .filterNot { it.isHidden }
            .mapNotNull { entry -> appTypoDistance(entry.labelWords, queryWords)?.let { entry.app to it } }
            .sortedBy { (_, distance) -> distance }
            .map { (app, _) -> app }
    }
}

/** Krótsze zapytanie pokazywałoby całą kategorię, zanim ktoś skończy pisać nazwę. */
private const val MIN_CATEGORY_QUERY_LENGTH = 3

/** Buduje [AppSearchIndex] z listy ułożonej alfabetycznie (tak zwraca ją `loadApps`). */
fun launcherAppSearchIndex(
    apps: List<LauncherApp>,
    hiddenApps: List<LauncherApp>,
    appTags: Map<String, List<String>>
): AppSearchIndex<LauncherApp> {
    val hiddenKeys = hiddenApps.mapTo(HashSet(), LauncherApp::stableKey)
    return AppSearchIndex(
        apps.map { app ->
            AppSearchEntry(
                app = app,
                stableKey = app.stableKey,
                label = app.label,
                tags = appTags[app.stableKey].orEmpty(),
                isHidden = app.stableKey in hiddenKeys,
                categoryKeywords = appCategoryKeywords(app.category)
            )
        }
    )
}

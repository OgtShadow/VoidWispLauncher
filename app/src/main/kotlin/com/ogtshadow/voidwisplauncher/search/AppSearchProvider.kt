package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.apps.filterLauncherAppSearch

/** Migawka danych, na których pracuje [AppSearchProvider]. */
data class AppSearchData(
    val apps: List<LauncherApp> = emptyList(),
    val hiddenApps: List<LauncherApp> = emptyList(),
    val appTags: Map<String, List<String>> = emptyMap()
)

/**
 * Dostawca wyników „aplikacje". Opakowuje istniejące dopasowanie po nazwie i tagach — sama logika
 * dopasowania nie zmienia się tutaj, zmienia się tylko sposób, w jaki wynik trafia na listę.
 *
 * Dane bierze przez [dataSource] zamiast przez konstruktor, bo lista aplikacji zmienia się w czasie
 * życia dostawcy (instalacja, odinstalowanie, edycja tagów).
 */
class AppSearchProvider(
    private val dataSource: () -> AppSearchData
) : SearchProvider {
    override val section = SearchSection.APPS

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        val data = dataSource()
        return filterLauncherAppSearch(
            apps = data.apps,
            hiddenApps = data.hiddenApps,
            query = query.raw,
            appTags = data.appTags
        ).map(::toSearchResult)
    }

    private fun toSearchResult(app: LauncherApp) = SearchResult(
        id = app.stableKey,
        title = app.label,
        subtitle = null,
        section = SearchSection.APPS,
        payload = SearchResultPayload.App(app)
    )
}

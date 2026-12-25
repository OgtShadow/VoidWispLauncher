package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.AppSearchIndex
import com.ogtshadow.voidwisplauncher.apps.LauncherApp

/**
 * Dostawca wyników „aplikacje". Samo dopasowanie jest w [AppSearchIndex].
 *
 * Indeks bierze przez [index] zamiast przez konstruktor, bo lista aplikacji zmienia się w czasie
 * życia dostawcy (instalacja, odinstalowanie, edycja tagów).
 */
class AppSearchProvider(
    private val index: () -> AppSearchIndex<LauncherApp>
) : SearchProvider {
    override val section = SearchSection.APPS

    override suspend fun search(query: SearchQuery): List<SearchResult> =
        index().search(query.normalized).map(::toSearchResult)

    private fun toSearchResult(app: LauncherApp) = SearchResult(
        id = app.stableKey,
        title = app.label,
        subtitle = null,
        section = SearchSection.APPS,
        payload = SearchResultPayload.App(app)
    )
}

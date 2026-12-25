package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.AppSearchIndex
import com.ogtshadow.voidwisplauncher.apps.LauncherApp

/**
 * Dostawca wyników „aplikacje". Samo dopasowanie jest w [AppSearchIndex].
 *
 * Indeks bierze przez [index] zamiast przez konstruktor, bo lista aplikacji zmienia się w czasie
 * życia dostawcy (instalacja, odinstalowanie, edycja tagów). [learnedChoices] to nauka wyborów:
 * zmienia tylko kolejność trafień (`U1`, `U2`).
 */
class AppSearchProvider(
    private val index: () -> AppSearchIndex<LauncherApp>,
    private val learnedChoices: () -> List<LearnedChoice> = { emptyList() }
) : SearchProvider {
    override val section = SearchSection.APPS

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        val index = index()
        val matches = index.search(query.normalized)
        val isGuess = matches.isEmpty()
        val found = if (isGuess) index.searchWithTypos(query.normalized) else matches
        return found
            .promoted(learnedChoices().preferredApps(query.normalized), LauncherApp::stableKey)
            .map { toSearchResult(it, isGuess) }
    }

    private fun toSearchResult(app: LauncherApp, isGuess: Boolean) = SearchResult(
        id = app.stableKey,
        title = app.label,
        subtitle = null,
        section = SearchSection.APPS,
        payload = SearchResultPayload.App(app),
        isGuess = isGuess
    )
}

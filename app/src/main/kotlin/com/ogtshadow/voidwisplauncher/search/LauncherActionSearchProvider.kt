package com.ogtshadow.voidwisplauncher.search

/**
 * Dostawca wyników „akcje launchera" (B6). Wszystko w pamięci, więc nie włącza wygaszania.
 *
 * @param titleOf nazwa akcji do wyświetlenia; podawana z zewnątrz, żeby dostawca nie zależał od
 *   zasobów Androida i dał się testować na JVM.
 * @param subtitleOf druga linia wiersza, np. bieżąca pogoda przy akcji „Pogoda" (`O7`).
 */
class LauncherActionSearchProvider(
    private val titleOf: (LauncherActionId) -> String,
    private val subtitleOf: (LauncherActionId) -> String? = { null }
) : SearchProvider {
    override val section = SearchSection.LAUNCHER

    override suspend fun search(query: SearchQuery): List<SearchResult> =
        launcherActionsMatching(
            normalizedQuery = query.normalized,
            onlyLauncher = query.mode == SearchMode.LAUNCHER
        ).map { action ->
            SearchResult(
                id = "launcher:${action.name}",
                title = titleOf(action),
                subtitle = subtitleOf(action),
                section = SearchSection.LAUNCHER,
                payload = SearchResultPayload.LauncherAction(action)
            )
        }
}

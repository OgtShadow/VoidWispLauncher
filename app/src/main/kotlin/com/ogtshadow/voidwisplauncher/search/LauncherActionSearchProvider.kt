package com.ogtshadow.voidwisplauncher.search

/**
 * Dostawca wyników „akcje launchera" (B6). Wszystko w pamięci, więc nie włącza wygaszania.
 *
 * @param titleOf nazwa akcji do wyświetlenia; podawana z zewnątrz, żeby dostawca nie zależał od
 *   zasobów Androida i dał się testować na JVM.
 */
class LauncherActionSearchProvider(
    private val titleOf: (LauncherActionId) -> String
) : SearchProvider {
    override val section = SearchSection.LAUNCHER

    override suspend fun search(query: SearchQuery): List<SearchResult> =
        launcherActionsMatching(query.normalized).map { action ->
            SearchResult(
                id = "launcher:${action.name}",
                title = titleOf(action),
                subtitle = null,
                section = SearchSection.LAUNCHER,
                payload = SearchResultPayload.LauncherAction(action)
            )
        }
}

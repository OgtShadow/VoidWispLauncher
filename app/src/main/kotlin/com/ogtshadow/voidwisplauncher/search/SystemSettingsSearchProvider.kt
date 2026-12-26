package com.ogtshadow.voidwisplauncher.search

/**
 * Dostawca ustawień telefonu (`B2`).
 *
 * @param isAvailable czy telefon ma ten ekran; pytamy tylko o dopasowane, więc pierwsze wpisywanie
 *   nie czeka na sprawdzenie całej listy.
 */
class SystemSettingsSearchProvider(
    private val titleOf: (SystemSettingId) -> String,
    private val isAvailable: (SystemSettingId) -> Boolean
) : SearchProvider {
    override val section = SearchSection.SETTINGS

    override suspend fun search(query: SearchQuery): List<SearchResult> =
        systemSettingsMatching(
            normalizedQuery = query.normalized,
            onlyLauncher = query.mode == SearchMode.LAUNCHER
        ).filter(isAvailable).map { setting ->
            SearchResult(
                id = "setting:${setting.name}",
                title = titleOf(setting),
                subtitle = null,
                section = SearchSection.SETTINGS,
                payload = SearchResultPayload.SystemSetting(setting)
            )
        }
}

package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.AppShortcutEntry
import com.ogtshadow.voidwisplauncher.apps.filterAppShortcuts

/** Dostawca skrótów aplikacji (`B1`); czyta gotową listę z pamięci. */
class ShortcutSearchProvider(
    private val shortcutsSource: () -> List<AppShortcutEntry>
) : SearchProvider {
    override val section = SearchSection.SHORTCUTS

    override suspend fun search(query: SearchQuery): List<SearchResult> =
        filterAppShortcuts(shortcutsSource(), query.normalized).map { entry ->
            val shortcut = entry.shortcut
            SearchResult(
                id = "shortcut:${shortcut.profileSerial}:${shortcut.packageName}:${shortcut.id}",
                title = shortcut.labels.first(),
                subtitle = entry.appLabel,
                section = SearchSection.SHORTCUTS,
                payload = SearchResultPayload.Shortcut(
                    packageName = shortcut.packageName,
                    id = shortcut.id,
                    profileSerial = shortcut.profileSerial
                )
            )
        }
}

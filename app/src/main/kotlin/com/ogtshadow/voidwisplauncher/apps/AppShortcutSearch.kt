package com.ogtshadow.voidwisplauncher.apps

/**
 * Skrót udostępniany przez aplikację (`B1`), np. „Nowa rozmowa". Nazwy rozmów to często imiona,
 * więc skróty żyją tylko w pamięci procesu i nie trafiają do logów.
 *
 * @param labels nazwy skrótu; pierwsza jest wyświetlana, po pozostałych tylko się szuka.
 * @param isStatic wpisany na stałe w aplikacji; takie system każe pokazywać przed zmiennymi.
 */
data class AppShortcut(
    val packageName: String,
    val id: String,
    val profileSerial: Long,
    val labels: List<String>,
    val isStatic: Boolean,
    val rank: Int
) {
    val profilePackage: ProfilePackage get() = ProfilePackage(packageName, profileSerial)
}

/** Skrót przygotowany do wyszukiwania: wszystko, co zależy od nazw, policzone raz. */
class AppShortcutEntry(val shortcut: AppShortcut, val appLabel: String) {
    val normalizedAppLabel: String = normalizeAppSearchText(appLabel)
    val appWords: List<String> = searchWords(normalizedAppLabel)
    val normalizedLabels: List<String> = shortcut.labels.map(::normalizeAppSearchText)
    val labelWords: List<List<String>> = normalizedLabels.map(::searchWords)
    val allWords: List<String> = appWords + labelWords.flatten()
}

/**
 * Łączy skróty z nazwami ich aplikacji, w kolejności aplikacji z [appLabels]. Skrót bez aplikacji
 * na tej liście (ukrytej albo właśnie odinstalowanej) odpada (`H7`).
 */
fun appShortcutEntries(
    shortcuts: List<AppShortcut>,
    appLabels: Map<ProfilePackage, String>
): List<AppShortcutEntry> {
    val byPackage = shortcuts.groupBy(AppShortcut::profilePackage)
    return appLabels.flatMap { (profilePackage, appLabel) ->
        byPackage[profilePackage].orEmpty()
            .sortedWith(compareByDescending(AppShortcut::isStatic).thenBy(AppShortcut::rank))
            .map { AppShortcutEntry(it, appLabel) }
    }
}

/** Krócej pasowałoby zbyt wiele rozmów i czynności naraz (`H4`). */
private const val MIN_SHORTCUT_QUERY_LENGTH = 3

/** Kolejność poziomów to kolejność wyników: nazwa skrótu przed samą nazwą aplikacji (`G3`). */
private enum class ShortcutMatch { LABEL_PREFIX, LABEL_WORD, APP_AND_LABEL, APP_PREFIX, APP_WORD }

/** Skróty pasujące do zapytania, od najlepszego dopasowania. */
fun filterAppShortcuts(
    entries: List<AppShortcutEntry>,
    normalizedQuery: String
): List<AppShortcutEntry> {
    if (normalizedQuery.length < MIN_SHORTCUT_QUERY_LENGTH) return emptyList()
    val queryWords = searchWords(normalizedQuery)
    if (queryWords.isEmpty()) return emptyList()
    return entries
        .mapNotNull { entry -> shortcutMatch(entry, normalizedQuery, queryWords)?.let { entry to it } }
        .sortedBy { (_, match) -> match }
        .map { (entry, _) -> entry }
}

private fun shortcutMatch(
    entry: AppShortcutEntry,
    normalizedQuery: String,
    queryWords: List<String>
): ShortcutMatch? {
    val labelMatch = entry.normalizedLabels.indices
        .mapNotNull { appSearchMatch(entry.normalizedLabels[it], entry.labelWords[it], normalizedQuery, queryWords) }
        .minOrNull()
    val appMatch = appSearchMatch(entry.normalizedAppLabel, entry.appWords, normalizedQuery, queryWords)
    return when {
        labelMatch == AppSearchMatch.PREFIX -> ShortcutMatch.LABEL_PREFIX
        labelMatch == AppSearchMatch.WORD_PREFIX -> ShortcutMatch.LABEL_WORD
        appMatch == AppSearchMatch.PREFIX -> ShortcutMatch.APP_PREFIX
        appMatch == AppSearchMatch.WORD_PREFIX -> ShortcutMatch.APP_WORD
        // `aparat selfie`: słowa mogą pochodzić z obu nazw i nie muszą sąsiadować.
        queryWords.size > 1 && queryWords.all { word -> entry.allWords.any { it.startsWith(word) } } ->
            ShortcutMatch.APP_AND_LABEL
        else -> null
    }
}

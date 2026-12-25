package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.R

/** Akcja wykonywana na treści zapytania, a nie na znalezionym obiekcie. */
enum class SearchActionId {
    AI,
    /** Domyślna wyszukiwarka (`S4`). */
    WEB,
    PLAY_STORE,
    SHARE
}

/**
 * Akcja w postaci danych. Pasek renderuje listę takich pozycji w pętli, więc dołożenie albo
 * ukrycie akcji nie wymaga ruszania układu ekranu.
 */
data class SearchActionItem(
    val id: SearchActionId,
    val labelResource: Int,
    /** Gotowy napis zamiast [labelResource]: nazwa wyszukiwarki jest wyborem użytkownika. */
    val label: String? = null
)

/**
 * Akcje dostępne dla zapytania, w kolejności wyświetlania.
 *
 * Puste zapytanie nie daje żadnych akcji — pasek bez tekstu nie ma czego wysłać ani wyszukać.
 */
fun searchActionsFor(
    query: String,
    webEngineName: String = builtInSearchEngines.first().name
): List<SearchActionItem> {
    if (query.isBlank()) return emptyList()
    return listOf(
        SearchActionItem(SearchActionId.AI, R.string.search_with_ai),
        SearchActionItem(SearchActionId.WEB, R.string.search_web, label = webEngineName),
        SearchActionItem(SearchActionId.PLAY_STORE, R.string.search_play_store),
        SearchActionItem(SearchActionId.SHARE, R.string.share_search_text)
    )
}

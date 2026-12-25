package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.LauncherApp

/**
 * Sekcja wyników paska wyszukiwania. Kolejność stałych wyznacza kolejność sekcji na liście,
 * więc nowe sekcje dopisuj w miejscu, w którym mają się pojawić, a nie na końcu.
 */
enum class SearchSection {
    APPS,
    LAUNCHER,
    ACTIONS
}

/**
 * To, co pasek może zwrócić jako wynik. Celowo bez funkcji wykonującej akcję: wynik jest czystymi
 * danymi, dzięki czemu da się go porównywać, zapamiętywać w kompozycji i testować bez Androida.
 * Za wykonanie odpowiada warstwa UI, która rozpoznaje typ ładunku.
 */
sealed interface SearchResultPayload {
    data class App(val app: LauncherApp) : SearchResultPayload

    /** Funkcja samego launchera (ustawienia, pogoda, tapeta…) — patrz [LauncherActionId]. */
    data class LauncherAction(val id: LauncherActionId) : SearchResultPayload
}

/**
 * Pojedynczy wynik paska.
 *
 * @param id stabilny klucz wyniku, unikalny w obrębie całej listy — używany jako klucz pozycji listy.
 * @param subtitle druga linia; `null`, gdy wynik nie potrzebuje wyjaśnienia.
 */
data class SearchResult(
    val id: String,
    val title: String,
    val subtitle: String?,
    val section: SearchSection,
    val payload: SearchResultPayload
)

/** Wyciąga aplikacje z wyników, zachowując ich kolejność. */
fun List<SearchResult>.appsOnly(): List<LauncherApp> =
    mapNotNull { (it.payload as? SearchResultPayload.App)?.app }

/** Wyniki z sekcji akcji launchera, w kolejności dostawcy. */
fun List<SearchResult>.launcherActionsOnly(): List<SearchResult> =
    filter { it.payload is SearchResultPayload.LauncherAction }

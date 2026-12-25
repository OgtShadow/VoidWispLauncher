package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.AppSearchMatch
import com.ogtshadow.voidwisplauncher.apps.appSearchMatch

/**
 * Funkcja samego launchera, do której można dojść z paska (B6) — wszystko, co bez paska jest
 * schowane pod długim przytrzymaniem docka.
 *
 * @param keywords słowa, po których akcja się odnajduje, już znormalizowane (bez polskich znaków,
 *   małymi literami). Nazwa wyświetlana nie jest dopasowywana sama z siebie — jej słowa trzeba tu
 *   wpisać, żeby o dopasowaniu decydowała jedna, jawna lista.
 */
enum class LauncherActionId(val labelResource: Int, val keywords: List<String>) {
    SETTINGS(
        R.string.launcher_action_settings,
        listOf("ustawienia launchera", "launcher", "opcje", "konfiguracja", "settings")
    ),
    WEATHER(
        R.string.launcher_action_weather,
        listOf("pogoda", "prognoza", "temperatura", "weather")
    ),
    WALLPAPER(
        R.string.launcher_action_wallpaper,
        listOf("zmien tapete", "tapeta", "wallpaper")
    ),
    HIDDEN_APPS(
        R.string.launcher_action_hidden_apps,
        listOf("ukryte aplikacje", "ukryj", "hidden")
    ),
    APP_TAGS(
        R.string.launcher_action_app_tags,
        listOf("tagi aplikacji", "aliasy", "tags")
    ),
    BACKGROUND_PATTERN(
        R.string.launcher_action_background_pattern,
        listOf("wzor tla", "tlo", "wyglad", "pattern")
    ),
    DEFAULT_LAUNCHER(
        R.string.launcher_action_default_launcher,
        listOf("domyslny launcher", "ekran glowny", "home")
    ),
    SEARCH_SETTINGS(
        R.string.launcher_action_search_settings,
        listOf("ustawienia wyszukiwania", "wyszukiwanie", "kontakty", "search")
    )
}

/**
 * Akcje launchera wymagają co najmniej dwóch liter — jedna litera pasuje do połowy listy
 * i zasłaniałaby aplikacje, których ktoś faktycznie szuka.
 */
private const val MIN_LAUNCHER_ACTION_QUERY_LENGTH = 2

/** Dopasowania dość pewne, żeby pokazać akcję obok aplikacji. Skróty i inicjały to za mało. */
private val acceptedLauncherActionMatches = setOf(AppSearchMatch.PREFIX, AppSearchMatch.WORD_PREFIX)

/**
 * Akcje pasujące do zapytania, od najlepszego dopasowania; przy remisie decyduje kolejność
 * w [LauncherActionId].
 *
 * @param onlyLauncher tryb `>`: nie ma czego zasłaniać, więc wystarczy jedna litera, a bez tekstu
 *   widać wszystkie akcje.
 */
fun launcherActionsMatching(
    normalizedQuery: String,
    onlyLauncher: Boolean = false
): List<LauncherActionId> {
    if (onlyLauncher && normalizedQuery.isEmpty()) return LauncherActionId.entries
    if (!onlyLauncher && normalizedQuery.length < MIN_LAUNCHER_ACTION_QUERY_LENGTH) return emptyList()
    return LauncherActionId.entries
        .mapNotNull { action ->
            action.keywords
                .mapNotNull { keyword -> appSearchMatch(keyword, normalizedQuery) }
                .filter { it in acceptedLauncherActionMatches }
                .minOrNull()
                ?.let { bestMatch -> action to bestMatch }
        }
        .sortedBy { (_, bestMatch) -> bestMatch }
        .map { (action, _) -> action }
}

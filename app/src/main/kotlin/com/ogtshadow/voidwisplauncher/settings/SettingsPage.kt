package com.ogtshadow.voidwisplauncher.settings

/**
 * Strony ustawień. Hierarchia jest płytka: główna → sekcja → podstrona sekcji Aplikacje.
 * Publiczna, bo pasek wyszukiwania otwiera ustawienia od razu na konkretnej stronie.
 */
enum class SettingsPage {
    MAIN,
    APPS,
    APP_DEFAULTS,
    APP_TAGS,
    APP_HIDDEN,
    APP_USAGE,
    HOME,
    APPEARANCE,
    SEARCH,
    SEARCH_ENGINES
}

/** Strona, na którą prowadzi „wstecz”; `null` na stronie głównej oznacza wyjście z ustawień. */
internal fun SettingsPage.parent(): SettingsPage? = when (this) {
    SettingsPage.MAIN -> null
    SettingsPage.APP_DEFAULTS,
    SettingsPage.APP_TAGS,
    SettingsPage.APP_HIDDEN,
    SettingsPage.APP_USAGE -> SettingsPage.APPS
    SettingsPage.SEARCH_ENGINES -> SettingsPage.SEARCH
    SettingsPage.APPS,
    SettingsPage.HOME,
    SettingsPage.APPEARANCE,
    SettingsPage.SEARCH -> SettingsPage.MAIN
}

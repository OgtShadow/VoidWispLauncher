package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import java.time.LocalDate

/**
 * Sekcja wyników paska wyszukiwania. Kolejność stałych wyznacza kolejność sekcji na liście,
 * więc nowe sekcje dopisuj w miejscu, w którym mają się pojawić, a nie na końcu.
 */
enum class SearchSection {
    ANSWERS,
    APPS,
    CONTACTS,
    CALENDAR,
    LAUNCHER,
    SHORTCUTS,
    SETTINGS,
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

    /** Skrót aplikacji (`B1`), np. „Nowa rozmowa". */
    data class Shortcut(
        val packageName: String,
        val id: String,
        val profileSerial: Long
    ) : SearchResultPayload

    /** Ekran ustawień Androida (`B2`). */
    data class SystemSetting(val id: SystemSettingId) : SearchResultPayload

    /**
     * Kontakt z książki adresowej (`K1`). Sam identyfikator — numery do menu „Zadzwoń”/„SMS”
     * czyta się w chwili akcji, nie trzyma w wyniku.
     */
    data class Contact(
        val id: Long,
        val lookupKey: String,
        val hasPhoneNumber: Boolean
    ) : SearchResultPayload

    /** Gotowa odpowiedź (działanie, przeliczenie, godzina); wybranie kopiuje [copyText]. */
    data class Answer(val copyText: String) : SearchResultPayload

    /** Wybieranie wpisanego numeru (`K11`) — otwiera aplikację telefonu, samo nie dzwoni. */
    data class DialNumber(val number: String) : SearchResultPayload

    /** Szukanie [text] w wyszukiwarce o skrócie [engineKey] (`S1`). */
    data class WebSearch(val engineKey: String, val text: String) : SearchResultPayload

    /** Strona [url] (`W1`); [text] to adres tak, jak go wpisano. */
    data class OpenUrl(val url: String, val text: String) : SearchResultPayload

    /** Pytanie do wybranej aplikacji AI (`S5`). */
    data class AskAi(val text: String) : SearchResultPayload

    /** Wpisuje [text] do pola zamiast cokolwiek otwierać (`S2`). */
    data class FillQuery(val text: String) : SearchResultPayload

    /** Wydarzenie z kalendarza (`T5`); czasy wskazują wystąpienie wydarzenia powtarzalnego. */
    data class CalendarEvent(
        val id: Long,
        val beginMillis: Long,
        val endMillis: Long
    ) : SearchResultPayload

    /** Aplikacja kalendarza otwarta na dniu [day] (`T3`). */
    data class CalendarDay(val day: LocalDate) : SearchResultPayload

    /** Okno nowego kontaktu z wypełnionym numerem albo imieniem (`K11`, `K12`). */
    data class AddContact(val number: String?, val name: String?) : SearchResultPayload
}

/**
 * Pojedynczy wynik paska.
 *
 * @param id stabilny klucz wyniku, unikalny w obrębie całej listy — używany jako klucz pozycji listy.
 * @param subtitle druga linia; `null`, gdy wynik nie potrzebuje wyjaśnienia.
 * @param isGuess wynik zgadywany (literówka) — pokazywany tylko wtedy, gdy pasek nie ma nic pewnego.
 */
data class SearchResult(
    val id: String,
    val title: String,
    val subtitle: String?,
    val section: SearchSection,
    val payload: SearchResultPayload,
    val isGuess: Boolean = false
)

/** Wyciąga aplikacje z wyników, zachowując ich kolejność. */
fun List<SearchResult>.appsOnly(): List<LauncherApp> =
    mapNotNull { (it.payload as? SearchResultPayload.App)?.app }
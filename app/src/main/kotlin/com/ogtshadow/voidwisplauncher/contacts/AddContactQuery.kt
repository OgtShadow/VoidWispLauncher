package com.ogtshadow.voidwisplauncher.contacts

import com.ogtshadow.voidwisplauncher.apps.AppSearchMatch
import com.ogtshadow.voidwisplauncher.apps.appSearchMatch
import com.ogtshadow.voidwisplauncher.apps.normalizeAppSearchText

/**
 * Prośba o nowy kontakt wypisana słownie (`K12`).
 *
 * @param name imię i nazwisko do wpisania w okno nowego kontaktu; `null`, gdy wpisano samo
 *   „dodaj kontakt".
 */
data class AddContactRequest(val name: String?)

/** Frazy, po których pasek proponuje dodanie kontaktu. Znormalizowane. */
private val addContactPhrases = listOf(
    listOf("dodaj", "kontakt"),
    listOf("nowy", "kontakt")
)

/**
 * Trzy litery, nie dwie jak przy akcjach launchera: `no` i `do` zaczynają zbyt wiele zwykłych
 * zapytań (`notatki`, `dokumenty`).
 */
private const val MIN_ADD_CONTACT_QUERY_LENGTH = 3

private val whitespace = Regex("\\s+")

/**
 * `dod`, `nowy k`, `kontakt` → prośba bez imienia; `dodaj kontakt Jan Kowalski` → z imieniem
 * w oryginalnej pisowni; wszystko inne → `null`.
 */
fun addContactRequestOf(raw: String): AddContactRequest? {
    val words = raw.trim().split(whitespace).filter(String::isNotEmpty)
    if (words.isEmpty()) return null

    if (words.size > 2) {
        val leading = words.take(2).map(::normalizeAppSearchText)
        if (leading in addContactPhrases) {
            return AddContactRequest(name = words.drop(2).joinToString(" "))
        }
    }

    val normalizedQuery = normalizeAppSearchText(words.joinToString(" "))
    if (normalizedQuery.length < MIN_ADD_CONTACT_QUERY_LENGTH) return null
    val matchesPhrase = addContactPhrases.any { phrase ->
        appSearchMatch(phrase.joinToString(" "), normalizedQuery) in
            setOf(AppSearchMatch.PREFIX, AppSearchMatch.WORD_PREFIX)
    }
    return if (matchesPhrase) AddContactRequest(name = null) else null
}

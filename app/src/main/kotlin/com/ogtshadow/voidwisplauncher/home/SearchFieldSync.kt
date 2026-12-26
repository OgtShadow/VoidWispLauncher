package com.ogtshadow.voidwisplauncher.home

/**
 * Pilnuje, żeby pole wyszukiwania nie cofało liter przy szybkim pisaniu.
 *
 * Wpisany tekst wraca do pola z ViewModelu chwilę po naciśnięciu klawisza, czasem już po następnym.
 * Taki powrót trzeba pominąć, a tekst wstawiony z zewnątrz (historia, prefiks, wyczyszczenie po
 * uruchomieniu aplikacji) — przyjąć.
 */
internal class SearchFieldSync(initialQuery: String) {
    private var knownQuery = initialQuery
    private val typed = ArrayDeque<String>()

    fun onTyped(text: String) {
        typed += text
    }

    /** Tekst, który ma zastąpić zawartość pola, albo `null`, gdy pole ma zostać takie, jakie jest. */
    fun replacementFor(query: String, fieldText: String): String? {
        if (query == knownQuery) {
            if (typed.lastOrNull() == query) typed.clear()
            return null
        }
        knownQuery = query
        val returned = typed.indexOf(query)
        if (returned >= 0) {
            repeat(returned + 1) { typed.removeFirst() }
            return null
        }
        typed.clear()
        return query.takeIf { it != fieldText }
    }
}

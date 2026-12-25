package com.ogtshadow.voidwisplauncher.apps

private const val MIN_LENGTH_FOR_ONE_TYPO = 4
private const val MIN_LENGTH_FOR_TWO_TYPOS = 7

/** Ile błędów wybaczamy w słowie tej długości; w krótkich każdy błąd daje już inne słowo. */
private fun allowedTypos(word: String): Int = when {
    // Cyfry wpisuje się świadomie: „2048" to nie literówka w „2045".
    word.any(Char::isDigit) -> 0
    word.length >= MIN_LENGTH_FOR_TWO_TYPOS -> 2
    word.length >= MIN_LENGTH_FOR_ONE_TYPO -> 1
    else -> 0
}

/**
 * Łączna liczba literówek, przy której każde słowo zapytania jest początkiem któregoś słowa nazwy
 * (`U3`); `null`, gdy nazwa nie pasuje nawet z wybaczonymi błędami.
 */
fun appTypoDistance(labelWords: List<String>, queryWords: List<String>): Int? {
    if (queryWords.isEmpty()) return null
    var total = 0
    for (queryWord in queryWords) {
        val allowed = allowedTypos(queryWord)
        val best = labelWords.minOfOrNull { prefixDistance(queryWord, it) } ?: return null
        if (best > allowed) return null
        total += best
    }
    return total
}

/**
 * Najmniejsza liczba zmian (wstawienie, usunięcie, zamiana litery, przestawienie dwóch sąsiednich)
 * między zapytaniem a dowolnym początkiem słowa — użytkownik zwykle nie kończy pisać nazwy.
 */
internal fun prefixDistance(query: String, word: String): Int {
    // Dalsze litery słowa nie mogą już zmniejszyć odległości przy najwyżej dwóch błędach.
    val length = minOf(word.length, query.length + 2)
    var beforePrevious = IntArray(length + 1)
    var previous = IntArray(length + 1) { it }
    var current = IntArray(length + 1)
    for (i in 1..query.length) {
        current[0] = i
        for (j in 1..length) {
            val cost = if (query[i - 1] == word[j - 1]) 0 else 1
            var best = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
            if (i > 1 && j > 1 && query[i - 1] == word[j - 2] && query[i - 2] == word[j - 1]) {
                best = minOf(best, beforePrevious[j - 2] + 1)
            }
            current[j] = best
        }
        val recycled = beforePrevious
        beforePrevious = previous
        previous = current
        current = recycled
    }
    return previous.min()
}

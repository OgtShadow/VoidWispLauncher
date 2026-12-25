package com.ogtshadow.voidwisplauncher.apps

import java.text.Collator
import java.util.Locale

/** Litera na szynie indeksu i indeks elementu `LazyColumn`, do którego prowadzi. */
data class LetterPosition(
    val letter: String,
    val itemIndex: Int
)

/**
 * Pozycje szyny liter dla listy w trybie przeglądania, która emituje kolejno:
 * aplikacje częste, nagłówek „Pozostałe” (gdy [otherLetters] nie jest puste) i — po rozwinięciu —
 * pozostałe aplikacje.
 *
 * Litery są unikalne i posortowane alfabetycznie (polski collator), a każda prowadzi do
 * pierwszego wystąpienia na liście, z uwzględnieniem wiersza nagłówka.
 */
fun letterIndexPositions(
    frequentLetters: List<String>,
    otherLetters: List<String>,
    otherExpanded: Boolean
): List<LetterPosition> {
    val firstItemIndex = LinkedHashMap<String, Int>()
    frequentLetters.forEachIndexed { index, letter -> firstItemIndex.putIfAbsent(letter, index) }
    if (otherExpanded && otherLetters.isNotEmpty()) {
        val otherStart = frequentLetters.size + 1
        otherLetters.forEachIndexed { index, letter ->
            firstItemIndex.putIfAbsent(letter, otherStart + index)
        }
    }
    val collator = Collator.getInstance(Locale.forLanguageTag("pl-PL"))
    return firstItemIndex.entries
        .sortedWith { first, second -> collator.compare(first.key, second.key) }
        .map { LetterPosition(it.key, it.value) }
}

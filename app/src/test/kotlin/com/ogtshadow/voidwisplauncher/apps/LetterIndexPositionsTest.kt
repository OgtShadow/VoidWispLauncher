package com.ogtshadow.voidwisplauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class LetterIndexPositionsTest {
    @Test
    fun frequentOnlyMapsLettersToFirstOccurrence() {
        val positions = letterIndexPositions(
            frequentLetters = listOf("A", "A", "C", "M"),
            otherLetters = listOf("B"),
            otherExpanded = false
        )

        assertEquals(
            listOf(LetterPosition("A", 0), LetterPosition("C", 2), LetterPosition("M", 3)),
            positions
        )
    }

    @Test
    fun expandedOtherSectionSkipsHeaderRow() {
        val positions = letterIndexPositions(
            frequentLetters = listOf("A", "C"),
            otherLetters = listOf("D", "E"),
            otherExpanded = true
        )

        // 0 = A, 1 = C, 2 = nagłówek „Pozostałe”, 3 = D, 4 = E
        assertEquals(LetterPosition("D", 3), positions.single { it.letter == "D" })
        assertEquals(LetterPosition("E", 4), positions.single { it.letter == "E" })
    }

    @Test
    fun expandedLettersAreAlphabeticalAndUnique() {
        val positions = letterIndexPositions(
            frequentLetters = listOf("K", "Z"),
            otherLetters = listOf("A", "K", "Ł", "L"),
            otherExpanded = true
        )

        assertEquals(listOf("A", "K", "L", "Ł", "Z"), positions.map { it.letter })
        // Litera obecna w obu grupach prowadzi do pierwszego wystąpienia (grupa częsta).
        assertEquals(0, positions.single { it.letter == "K" }.itemIndex)
    }

    @Test
    fun polishLettersSortAfterTheirBaseLetter() {
        val positions = letterIndexPositions(
            frequentLetters = listOf("Ś", "S", "B", "Ą", "A"),
            otherLetters = emptyList(),
            otherExpanded = true
        )

        assertEquals(listOf("A", "Ą", "B", "S", "Ś"), positions.map { it.letter })
    }

    @Test
    fun emptyListsGiveNoPositions() {
        assertEquals(emptyList<LetterPosition>(), letterIndexPositions(emptyList(), emptyList(), true))
    }
}

package com.ogtshadow.voidwisplauncher.search

import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarSearchProviderTest {
    /** Sobota. */
    private val today = LocalDate.of(2026, 12, 26)
    private val provider = CalendarSearchProvider(
        texts = CalendarSearchTexts(
            today = "dziś",
            tomorrow = "jutro",
            dayAfterTomorrow = "pojutrze",
            openDay = { "Otwórz kalendarz: $it" }
        ),
        today = { today }
    )

    private fun search(text: String) = runBlocking { provider.search(SearchQuery.of(text)) }

    @Test
    fun dayQueryOpensCalendarOnThatDay() {
        val result = search("jutro").single()

        assertEquals("Otwórz kalendarz: jutro", result.title)
        assertEquals(SearchResultPayload.CalendarDay(today.plusDays(1)), result.payload)
    }

    @Test
    fun weekdayShowsItsDate() {
        assertEquals("Otwórz kalendarz: piątek, 1 sty", search("piątek").single().title)
    }

    @Test
    fun otherTextHasNoCalendarRow() {
        assertTrue(search("gmail").isEmpty())
    }
}

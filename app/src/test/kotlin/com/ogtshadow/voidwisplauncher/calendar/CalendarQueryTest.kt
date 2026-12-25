package com.ogtshadow.voidwisplauncher.calendar

import com.ogtshadow.voidwisplauncher.apps.normalizeAppSearchText
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarQueryTest {
    /** Sobota. */
    private val today = LocalDate.of(2026, 12, 26)

    private fun dayOf(text: String) = calendarDayOf(normalizeAppSearchText(text), today)

    @Test
    fun relativeDaysAndTheirPrefixes() {
        assertEquals(today, dayOf("dziś"))
        assertEquals(today, dayOf("Dzisiaj"))
        assertEquals(today.plusDays(1), dayOf("jutro"))
        assertEquals(today.plusDays(1), dayOf("jut"))
        assertEquals(today.plusDays(2), dayOf("pojutrze"))
    }

    @Test
    fun weekdayIsTheNextOne() {
        assertEquals(LocalDate.of(2026, 12, 28), dayOf("poniedziałek"))
        assertEquals(LocalDate.of(2026, 12, 30), dayOf("w środę"))
        assertEquals(LocalDate.of(2027, 1, 1), dayOf("piątek"))
        assertEquals("ten sam dzień tygodnia to za tydzień", LocalDate.of(2027, 1, 2), dayOf("sobota"))
    }

    @Test
    fun otherTextIsNotADay() {
        assertNull(dayOf("ju"))
        assertNull(dayOf("w"))
        assertNull(dayOf("jutrox"))
        assertNull(dayOf("spotkanie jutro"))
        assertNull(dayOf(""))
    }
}

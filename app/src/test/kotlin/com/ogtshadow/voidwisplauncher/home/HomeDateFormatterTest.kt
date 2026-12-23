package com.ogtshadow.voidwisplauncher.home

import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeDateFormatterTest {
    private val weekdays = arrayOf("nd", "pn", "wt", "sr", "cz", "pt", "sb")

    @Test
    fun formatsAllWeekdaysBeforeTheDate() {
        val firstDay = Instant.parse("2026-12-21T12:00:00Z").toEpochMilli()
        val expected = listOf(
            "pn 21/12/26", "wt 22/12/26", "sr 23/12/26", "cz 24/12/26",
            "pt 25/12/26", "sb 26/12/26", "nd 27/12/26"
        )
        expected.forEachIndexed { index, text ->
            assertEquals(
                text,
                formatLauncherDate(
                    date = Date(firstDay + index * 86_400_000L),
                    weekdays = weekdays,
                    locale = Locale.US,
                    timeZone = TimeZone.getTimeZone("UTC")
                )
            )
        }
    }

    @Test
    fun weekdayUsesTheSameTimeZoneAsTheDate() {
        val result = formatLauncherDate(
            date = Date.from(Instant.parse("2026-12-21T00:30:00Z")),
            weekdays = weekdays,
            locale = Locale.US,
            timeZone = TimeZone.getTimeZone("America/Los_Angeles")
        )

        assertEquals("nd 20/12/26", result)
    }
}

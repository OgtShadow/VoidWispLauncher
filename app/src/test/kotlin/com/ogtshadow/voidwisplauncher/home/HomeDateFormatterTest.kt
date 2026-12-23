package com.ogtshadow.voidwisplauncher.home

import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeDateFormatterTest {
    @Test
    fun formatsDateAsDayMonthTwoDigitYear() {
        val result = formatLauncherDate(
            date = Date(0),
            locale = Locale.US,
            timeZone = TimeZone.getTimeZone("UTC")
        )

        assertEquals("01/01/70", result)
    }
}

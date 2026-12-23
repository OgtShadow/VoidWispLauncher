package com.ogtshadow.voidwisplauncher.home

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatLauncherDate(
    date: Date,
    weekdays: Array<String>,
    locale: Locale = Locale.getDefault(),
    timeZone: TimeZone = TimeZone.getDefault()
): String {
    val calendar = Calendar.getInstance(timeZone, locale).apply { time = date }
    val weekday = weekdays[calendar.get(Calendar.DAY_OF_WEEK) - 1]
    val formattedDate = SimpleDateFormat("dd/MM/yy", locale).apply {
        this.timeZone = timeZone
    }.format(date)
    return "$weekday $formattedDate"
}

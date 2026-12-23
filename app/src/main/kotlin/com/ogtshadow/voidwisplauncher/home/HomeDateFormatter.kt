package com.ogtshadow.voidwisplauncher.home

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatLauncherDate(
    date: Date,
    locale: Locale = Locale.getDefault(),
    timeZone: TimeZone = TimeZone.getDefault()
): String = SimpleDateFormat("dd/MM/yy", locale).apply {
    this.timeZone = timeZone
}.format(date)

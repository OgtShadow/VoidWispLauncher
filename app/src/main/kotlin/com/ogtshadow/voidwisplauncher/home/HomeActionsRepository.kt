package com.ogtshadow.voidwisplauncher.home

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract

class HomeActionsRepository(context: Context) {
    private val applicationContext = context.applicationContext

    fun showAlarms() {
        launch(Intent(AlarmClock.ACTION_SHOW_ALARMS))
    }

    fun openCalendar(timeMillis: Long) {
        val calendarUri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(timeMillis.toString())
            .build()
        launch(Intent(Intent.ACTION_VIEW, calendarUri))
    }

    private fun launch(intent: Intent) {
        applicationContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

package com.ogtshadow.voidwisplauncher.home

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract

class HomeActionsRepository(context: Context) {
    private val applicationContext = context.applicationContext

    fun showAlarms() {
        launch(Intent(AlarmClock.ACTION_SHOW_ALARMS))
    }

    /** @param packageName aplikacja kalendarza; `null` — wybór należy do systemu. */
    fun openCalendar(timeMillis: Long, packageName: String? = null) {
        val calendarUri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(timeMillis.toString())
            .build()
        launch(Intent(Intent.ACTION_VIEW, calendarUri).setPackage(packageName))
    }

    /** Czasy wystąpienia są konieczne: bez nich powtarzalne otwiera się na pierwszym dniu serii. */
    fun openCalendarEvent(
        eventId: Long,
        beginMillis: Long,
        endMillis: Long,
        packageName: String? = null
    ) {
        val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        launch(
            Intent(Intent.ACTION_VIEW, eventUri)
                .setPackage(packageName)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        )
    }

    /** Systemowy wybór tapety. Chooser, bo na części urządzeń obsługuje to kilka aplikacji. */
    fun openWallpaperPicker(chooserTitle: String) {
        launch(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), chooserTitle))
    }

    private fun launch(intent: Intent) {
        applicationContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

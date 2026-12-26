package com.ogtshadow.voidwisplauncher.home

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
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
        val intent = Intent(Intent.ACTION_VIEW)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, timeMillis)
            .setPackage(packageName)
        launchCalendar(intent, calendarUri, DAY_TYPE)
    }

    /** Czasy wystąpienia są konieczne: bez nich powtarzalne otwiera się na pierwszym dniu serii. */
    fun openCalendarEvent(
        eventId: Long,
        beginMillis: Long,
        endMillis: Long,
        packageName: String? = null
    ) {
        val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        val intent = Intent(Intent.ACTION_VIEW)
            .setPackage(packageName)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        launchCalendar(intent, eventUri, EVENT_TYPE)
    }

    /**
     * Kalendarze przyjmują adres razem z typem danych. System ustala typ, pytając magazyn
     * kalendarza, a bez zgody na jego odczyt może go nie dostać — wtedy żadna aplikacja nie pasuje.
     * Dlatego podajemy typ wprost, a adres bez typu zostaje dla aplikacji, które go nie oczekują.
     */
    private fun launchCalendar(intent: Intent, uri: Uri, type: String) {
        try {
            launch(Intent(intent).setDataAndType(uri, type))
        } catch (_: ActivityNotFoundException) {
            launch(Intent(intent).setData(uri))
        }
    }

    /** Systemowy wybór tapety. Chooser, bo na części urządzeń obsługuje to kilka aplikacji. */
    fun openWallpaperPicker(chooserTitle: String) {
        launch(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), chooserTitle))
    }

    private fun launch(intent: Intent) {
        applicationContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private companion object {
        const val DAY_TYPE = "time/epoch"
        const val EVENT_TYPE = "vnd.android.cursor.item/event"
    }
}

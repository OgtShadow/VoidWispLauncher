package com.ogtshadow.voidwisplauncher.calendar

import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.ogtshadow.voidwisplauncher.search.ObservedSource
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow

/**
 * Wydarzenia z najbliższych 30 dni dla paska wyszukiwania (Etap 15) — zasady w [ObservedSource].
 *
 * Zakres liczy się od dzisiaj, więc oprócz zmian w kalendarzu przeładowuje go też nowy dzień oraz
 * zmiana zegara albo strefy.
 */
class CalendarRepository(context: Context) {
    private val applicationContext = context.applicationContext
    private val contentResolver = applicationContext.contentResolver
    private val source = ObservedSource(
        contentResolver = contentResolver,
        uri = CalendarContract.CONTENT_URI,
        tag = TAG,
        load = ::load
    )
    val events: StateFlow<List<CalendarEvent>> = source.items
    val isLoaded: StateFlow<Boolean> = source.isLoaded

    private val dayReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = source.reload()
    }

    fun setActive(isActive: Boolean) {
        if (isActive == source.isActive) return
        source.setActive(isActive)
        if (isActive) {
            ContextCompat.registerReceiver(
                applicationContext,
                dayReceiver,
                IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } else {
            applicationContext.unregisterReceiver(dayReceiver)
        }
    }

    fun close() {
        setActive(false)
        source.close()
    }

    /** `Instances` sam rozwija wydarzenia powtarzalne na pojedyncze wystąpienia. */
    private suspend fun load(): List<CalendarEvent> {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        // Całodniowe są zapisane w UTC, więc zakres obejmuje dzień w obu strefach.
        val dayStart = today.atStartOfDay(zone).toInstant()
        val utcDayStart = today.atStartOfDay(ZoneOffset.UTC).toInstant()
        val from = minOf(dayStart, utcDayStart).toEpochMilli()
        val to = maxOf(dayStart, utcDayStart).plusSeconds(DAYS_AHEAD * SECONDS_PER_DAY).toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .also { ContentUris.appendId(it, from) }
            .also { ContentUris.appendId(it, to) }
            .build()
        val events = mutableListOf<CalendarEvent>()
        contentResolver.query(
            uri,
            PROJECTION,
            "${CalendarContract.Instances.VISIBLE} = 1",
            null,
            CalendarContract.Instances.BEGIN
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
            val titleColumn = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
            val locationColumn = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
            val beginColumn = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
            val endColumn = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
            val allDayColumn = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
            val attendeeColumn =
                cursor.getColumnIndexOrThrow(CalendarContract.Instances.SELF_ATTENDEE_STATUS)
            val statusColumn = cursor.getColumnIndexOrThrow(CalendarContract.Instances.STATUS)
            while (cursor.moveToNext()) {
                currentCoroutineContext().ensureActive()
                // Sprawdzane tutaj, a nie w zapytaniu: oba pola bywają puste, a NULL w SQL
                // odrzuciłby zwykłe wydarzenia bez zaproszeń.
                val declined = cursor.getInt(attendeeColumn) ==
                    CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED
                val cancelled = !cursor.isNull(statusColumn) &&
                    cursor.getInt(statusColumn) == CalendarContract.Instances.STATUS_CANCELED
                if (declined || cancelled) continue
                events += CalendarEvent.of(
                    id = cursor.getLong(idColumn),
                    title = cursor.getString(titleColumn),
                    location = cursor.getString(locationColumn),
                    beginMillis = cursor.getLong(beginColumn),
                    endMillis = cursor.getLong(endColumn),
                    allDay = cursor.getInt(allDayColumn) != 0
                )
            }
        }
        return events
    }

    private companion object {
        const val TAG = "CalendarRepository"
        const val DAYS_AHEAD = 31L
        const val SECONDS_PER_DAY = 86_400L

        val PROJECTION = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS,
            CalendarContract.Instances.STATUS
        )
    }
}

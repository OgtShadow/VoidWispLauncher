package com.ogtshadow.voidwisplauncher.home

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.ogtshadow.voidwisplauncher.R
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class HomeUiState(
    val isHomeRoleAvailable: Boolean = false,
    val isDefaultHome: Boolean = false,
    val homeIntentId: Long = 0,
    val timeText: String = "",
    val dateText: String = "",
    val errorMessage: String? = null
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val homeActionsRepository = HomeActionsRepository(application)
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    private val clockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateClock()
        }
    }
    private val timeFormatObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            updateClock()
        }
    }

    private var clockUpdatesRegistered = false

    init {
        getApplication<Application>().contentResolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.TIME_12_24),
            false,
            timeFormatObserver
        )
        updateClock()
    }

    override fun onCleared() {
        stopClockUpdates()
        getApplication<Application>().contentResolver.unregisterContentObserver(timeFormatObserver)
    }

    fun updateHomeRole(isAvailable: Boolean, isHeld: Boolean) {
        _uiState.update {
            it.copy(isHomeRoleAvailable = isAvailable, isDefaultHome = isHeld)
        }
    }

    fun showAlarms() {
        performHomeAction(R.string.alarm_app_unavailable) {
            homeActionsRepository.showAlarms()
        }
    }

    fun openCalendar() {
        performHomeAction(R.string.calendar_app_unavailable) {
            homeActionsRepository.openCalendar(System.currentTimeMillis())
        }
    }

    fun openWallpaperPicker() {
        performHomeAction(R.string.wallpaper_picker_unavailable) {
            homeActionsRepository.openWallpaperPicker(
                getApplication<Application>().getString(R.string.launcher_action_wallpaper)
            )
        }
    }

    fun showWeatherAppNotSelected() {
        showError(R.string.weather_app_not_selected)
    }

    fun showWeatherAppUnavailable() {
        showError(R.string.weather_app_unavailable)
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onHomeIntent() {
        _uiState.update { it.copy(homeIntentId = it.homeIntentId + 1) }
    }

    /**
     * Zegar tyka tylko wtedy, gdy launcher jest widoczny (wołane z `MainActivity.onStart`).
     * Po powrocie od razu odświeża godzinę, więc pominięte w tle minuty nie są widoczne.
     */
    fun startClockUpdates() {
        if (clockUpdatesRegistered) return
        clockUpdatesRegistered = true
        registerClockUpdates()
        updateClock()
    }

    /** Wołane z `MainActivity.onStop` — w tle nie ma po co budzić procesu co minutę. */
    fun stopClockUpdates() {
        if (!clockUpdatesRegistered) return
        clockUpdatesRegistered = false
        getApplication<Application>().unregisterReceiver(clockReceiver)
    }

    private fun registerClockUpdates() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_CONFIGURATION_CHANGED)
        }
        ContextCompat.registerReceiver(
            getApplication(),
            clockReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun updateClock() {
        val now = Date()
        val application = getApplication<Application>()
        val timeText = DateFormat.getTimeFormat(application).format(now)
        val dateText = formatLauncherDate(
            now,
            application.resources.getStringArray(R.array.home_weekdays),
            Locale.getDefault(),
            TimeZone.getDefault()
        )
        _uiState.update {
            it.copy(
                timeText = timeText,
                dateText = dateText
            )
        }
    }

    private inline fun performHomeAction(errorMessageResource: Int, action: () -> Unit) {
        try {
            action()
        } catch (exception: android.content.ActivityNotFoundException) {
            Log.e(TAG, "No app available for home widget action", exception)
            showError(errorMessageResource)
        } catch (exception: SecurityException) {
            Log.e(TAG, "Permission denied for home widget action", exception)
            showError(errorMessageResource)
        }
    }

    private fun showError(messageResource: Int) {
        val message = getApplication<Application>().getString(messageResource)
        _uiState.update { it.copy(errorMessage = message) }
    }

    private companion object {
        const val TAG = "HomeViewModel"
    }
}

package com.ogtshadow.voidwisplauncher.search

import android.content.Context
import android.content.Intent
import java.util.concurrent.ConcurrentHashMap

/** Które ekrany ustawień istnieją na tym telefonie i jak je otworzyć (`B2`). */
class SystemSettingsRepository(context: Context) {
    private val applicationContext = context.applicationContext

    /** Zestaw ekranów zmienia się najwyżej z aktualizacją systemu, więc wystarczy pytać raz. */
    private val availability = ConcurrentHashMap<SystemSettingId, Boolean>()

    fun isAvailable(setting: SystemSettingId): Boolean = availability.getOrPut(setting) {
        Intent(setting.action).resolveActivity(applicationContext.packageManager) != null
    }

    fun open(setting: SystemSettingId) {
        applicationContext.startActivity(
            Intent(setting.action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

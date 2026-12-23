package com.ogtshadow.voidwisplauncher.apps

import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.UserManager
import java.text.Collator
import java.util.Locale

class LauncherAppsRepository(context: Context) {
    private val launcherApps = checkNotNull(context.getSystemService(LauncherApps::class.java)) {
        "LauncherApps service is unavailable"
    }
    private val userManager = checkNotNull(context.getSystemService(UserManager::class.java)) {
        "UserManager service is unavailable"
    }

    fun registerCallback(callback: LauncherApps.Callback, handler: Handler) {
        launcherApps.registerCallback(callback, handler)
    }

    fun unregisterCallback(callback: LauncherApps.Callback) {
        launcherApps.unregisterCallback(callback)
    }

    fun loadApps(): List<LauncherApp> {
        val apps = launcherApps.profiles.flatMap { profile ->
            val profileSerial = userManager.getSerialNumberForUser(profile)
            launcherApps.getActivityList(null, profile).map { activity ->
                activity.toLauncherApp(profileSerial)
            }
        }
        val polishCollator = Collator.getInstance(Locale.forLanguageTag("pl-PL"))

        return apps.sortedWith { first, second ->
            val labelOrder = polishCollator.compare(first.label, second.label)
            if (labelOrder != 0) {
                labelOrder
            } else {
                first.stableKey.compareTo(second.stableKey)
            }
        }
    }

    fun launchApp(app: LauncherApp) {
        launcherApps.startMainActivity(app.componentName, app.user, null, null)
    }

    private fun LauncherActivityInfo.toLauncherApp(profileSerial: Long) = LauncherApp(
        componentName = componentName,
        user = user,
        profileSerial = profileSerial,
        label = label.toString()
    )
}

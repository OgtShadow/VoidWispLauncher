package com.ogtshadow.voidwisplauncher.apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.UserManager
import android.util.LruCache
import java.text.Collator
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class LauncherAppsRepository(context: Context) {
    private val applicationContext = context.applicationContext
    private val launcherApps =
        checkNotNull(applicationContext.getSystemService(LauncherApps::class.java)) {
        "LauncherApps service is unavailable"
    }
    private val userManager =
        checkNotNull(applicationContext.getSystemService(UserManager::class.java)) {
        "UserManager service is unavailable"
    }
    private val iconCache = object : LruCache<String, Bitmap>(ICON_CACHE_SIZE_KB) {
        override fun sizeOf(key: String, value: Bitmap) = max(1, value.byteCount / 1024)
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

    fun showAppDetails(app: LauncherApp) {
        launcherApps.startAppDetailsActivity(app.componentName, app.user, null, null)
    }

    fun loadAppIcon(app: LauncherApp): Bitmap {
        iconCache.get(app.stableKey)?.let { return it }

        val activity = launcherApps.getActivityList(app.componentName.packageName, app.user)
            .firstOrNull { it.componentName == app.componentName }
            ?: throw ActivityNotFoundException("Launcher activity is no longer available")
        val drawable = activity.getBadgedIcon(applicationContext.resources.displayMetrics.densityDpi)
        val fallbackSize = (ICON_FALLBACK_SIZE_DP * applicationContext.resources.displayMetrics.density)
            .roundToInt()
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: fallbackSize
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: fallbackSize
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
        iconCache.put(app.stableKey, bitmap)
        return bitmap
    }

    fun clearIconCache() {
        iconCache.evictAll()
    }

    private fun LauncherActivityInfo.toLauncherApp(profileSerial: Long) = LauncherApp(
        componentName = componentName,
        user = user,
        profileSerial = profileSerial,
        label = label.toString()
    )

    private companion object {
        const val ICON_CACHE_SIZE_KB = 8 * 1024
        const val ICON_FALLBACK_SIZE_DP = 48f
    }
}

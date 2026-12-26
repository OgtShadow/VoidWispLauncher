package com.ogtshadow.voidwisplauncher.apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import android.util.LruCache
import androidx.core.graphics.createBitmap
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ogtshadow.voidwisplauncher.storage.startOverWhenCorrupted
import java.io.IOException
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.max
import kotlin.math.roundToInt

private val Context.appGroupsDataStore by preferencesDataStore(
    name = "app_groups",
    corruptionHandler = startOverWhenCorrupted
)

fun isOwnLauncherPackage(packageName: String, ownPackageName: String): Boolean =
    packageName == ownPackageName

data class AppGroupState(
    val frequentApps: List<LauncherApp>,
    val otherApps: List<LauncherApp>,
    val hiddenApps: List<LauncherApp>,
    val usageAccessGranted: Boolean,
    val overrides: Map<String, AppGroupOverride>
)

/**
 * Jedna instancja na proces ([get]): wspólny uchwyt `LauncherApps` i jeden cache ikon dla listy
 * aplikacji i docka, zamiast dwóch kopii po 8 MB.
 */
class LauncherAppsRepository private constructor(context: Context) {
    private val applicationContext = context.applicationContext
    private val dataStore = applicationContext.appGroupsDataStore
    private val launcherApps =
        checkNotNull(applicationContext.getSystemService(LauncherApps::class.java)) {
        "LauncherApps service is unavailable"
    }
    private val userManager =
        checkNotNull(applicationContext.getSystemService(UserManager::class.java)) {
        "UserManager service is unavailable"
    }
    private val usageStatsManager =
        applicationContext.getSystemService(UsageStatsManager::class.java)
    private val appOpsManager =
        applicationContext.getSystemService(AppOpsManager::class.java)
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
        return sortLauncherApps(apps, LauncherApp::label, LauncherApp::stableKey)
    }

    fun launchApp(app: LauncherApp) {
        launcherApps.startMainActivity(app.componentName, app.user, null, null)
    }

    /** Bez zapisanych grup i tagów lista jest uboższa, ale nadal da się uruchamiać aplikacje. */
    private suspend fun readPreferences(): Preferences = try {
        dataStore.data.first()
    } catch (exception: IOException) {
        Log.e(TAG, "Unable to read app groups and tags", exception)
        emptyPreferences()
    }

    suspend fun loadAppGroups(apps: List<LauncherApp>): AppGroupState {
        val preferences = readPreferences()
        val overrides = preferences.asMap().entries
            .filter { it.key.name.startsWith(OVERRIDE_PREFIX) }
            .associate { entry ->
                entry.key.name.removePrefix(OVERRIDE_PREFIX) to
                    AppGroupOverride.fromStorageId(entry.value as? String)
            }
        val usageAccessGranted = hasUsageStatsAccess()
        val currentProfileSerial =
            userManager.getSerialNumberForUser(Process.myUserHandle())
        val today = Instant.now().atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()

        val automaticGroups = mutableMapOf<String, AppGroup>()
        val shouldCalculate = shouldRecalculateAppGroups(
            usageAccessGranted = usageAccessGranted,
            cacheVersion = preferences[CACHE_VERSION],
            lastCalculationDay = preferences[LAST_CALCULATION],
            today = today
        )
        if (shouldCalculate) {
            val now = System.currentTimeMillis()
            val begin = now - FRESH_USAGE_MILLIS
            val stats = usageStatsManager?.queryAndAggregateUsageStats(begin, now).orEmpty()
            apps.forEach { app ->
                if (app.profileSerial == currentProfileSerial &&
                    (overrides[app.stableKey] ?: AppGroupOverride.AUTO) == AppGroupOverride.AUTO
                ) {
                    val lastUsed = stats[app.componentName.packageName]?.lastTimeUsed ?: 0L
                    val group = resolveAutomaticAppGroup(
                        lastTimeUsed = lastUsed,
                        firstInstallTime = app.firstInstallTime(now),
                        now = now,
                        recentUsageMillis = FRESH_USAGE_MILLIS,
                        recentInstallMillis = NEW_APP_MILLIS
                    )
                    automaticGroups[app.stableKey] = group
                }
            }
            try {
                dataStore.edit { updated ->
                    apps.forEach { app ->
                        val group = automaticGroups[app.stableKey]
                        if (group == null) {
                            updated.remove(stringPreferencesKey(AUTO_PREFIX + app.stableKey))
                        } else {
                            updated[stringPreferencesKey(AUTO_PREFIX + app.stableKey)] = group.name
                        }
                    }
                    updated[LAST_CALCULATION] = today
                    updated[CACHE_VERSION] = APP_GROUP_CACHE_VERSION
                }
            } catch (exception: IOException) {
                // To tylko pamięć podręczna: policzone grupy i tak trafiają na ekran.
                Log.e(TAG, "Unable to save automatic app groups", exception)
            }
        } else {
            preferences.asMap().entries
                .filter { it.key.name.startsWith(AUTO_PREFIX) }
                .forEach { entry ->
                    val stableKey = entry.key.name.removePrefix(AUTO_PREFIX)
                    val group = (entry.value as? String)?.let {
                        runCatching { AppGroup.valueOf(it) }.getOrNull()
                    }
                    if (group != null) automaticGroups[stableKey] = group
                }
            val now = System.currentTimeMillis()
            apps.forEach { app ->
                if (app.profileSerial == currentProfileSerial &&
                    (overrides[app.stableKey] ?: AppGroupOverride.AUTO) == AppGroupOverride.AUTO &&
                    !automaticGroups.containsKey(app.stableKey) &&
                    app.firstInstallTime(now) >= now - NEW_APP_MILLIS
                ) {
                    automaticGroups[app.stableKey] = AppGroup.FREQUENT
                }
            }
        }

        val groups = partitionLauncherApps(
            apps = apps,
            overrides = overrides,
            automaticGroups = automaticGroups,
            usageAccessGranted = usageAccessGranted,
            currentProfileSerial = currentProfileSerial
        )
        return AppGroupState(
            frequentApps = groups.first,
            otherApps = groups.second,
            hiddenApps = groups.third,
            usageAccessGranted = usageAccessGranted,
            overrides = overrides
        )
    }

    suspend fun setAppGroupOverride(app: LauncherApp, override: AppGroupOverride) {
        dataStore.edit { preferences ->
            val key = stringPreferencesKey(OVERRIDE_PREFIX + app.stableKey)
            if (override == AppGroupOverride.AUTO) {
                preferences.remove(key)
            } else {
                preferences[key] = override.storageId
            }
        }
    }

    suspend fun loadAppTags(apps: List<LauncherApp>): Map<String, List<String>> {
        val preferences = readPreferences()
        return apps.associate { app ->
            val raw = preferences[stringPreferencesKey(TAG_PREFIX + app.stableKey)]
            val tags = raw?.let {
                runCatching {
                    val array = JSONArray(it)
                    List(array.length()) { index -> array.getString(index).trim() }
                        .filter(String::isNotBlank)
                        .distinct()
                }.getOrElse { emptyList() }
            }.orEmpty()
            app.stableKey to tags
        }
    }

    suspend fun setAppTags(app: LauncherApp, tags: List<String>) {
        val normalizedTags = tags
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinctBy { normalizeAppSearchText(it) }
        dataStore.edit { preferences ->
            val key = stringPreferencesKey(TAG_PREFIX + app.stableKey)
            if (normalizedTags.isEmpty()) {
                preferences.remove(key)
            } else {
                val array = JSONArray()
                normalizedTags.forEach(array::put)
                preferences[key] = array.toString()
            }
        }
    }

    fun hasUsageStatsAccess(): Boolean {
        val appOps = appOpsManager ?: return false
        return appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            applicationContext.packageName
        ) == AppOpsManager.MODE_ALLOWED
    }

    private fun LauncherApp.firstInstallTime(now: Long): Long {
        return runCatching {
            applicationContext.packageManager
                .getPackageInfo(componentName.packageName, 0)
                .firstInstallTime
        }.getOrDefault(now)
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
        val bitmap = createBitmap(width, height)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
        iconCache.put(app.stableKey, bitmap)
        return bitmap
    }

    fun clearIconCache() {
        iconCache.evictAll()
    }

    /** Usuwa tylko ikony zmienionych pakietów; pozostałe są nadal aktualne. */
    fun evictIcons(packages: Set<ProfilePackage>) {
        appKeysOf(iconCache.snapshot().keys, packages).forEach(iconCache::remove)
    }

    fun profilePackage(packageName: String, user: UserHandle) =
        ProfilePackage(packageName, userManager.getSerialNumberForUser(user))

    private fun LauncherActivityInfo.toLauncherApp(profileSerial: Long) = LauncherApp(
        componentName = componentName,
        user = user,
        profileSerial = profileSerial,
        label = label.toString(),
        category = applicationInfo.category
    )

    companion object {
        private const val TAG = "LauncherAppsRepository"
        private const val ICON_CACHE_SIZE_KB = 8 * 1024
        private const val ICON_FALLBACK_SIZE_DP = 48f
        private const val FRESH_USAGE_MILLIS = 14L * 24L * 60L * 60L * 1000L
        private const val NEW_APP_MILLIS = 7L * 24L * 60L * 60L * 1000L
        private const val OVERRIDE_PREFIX = "override:"
        private const val AUTO_PREFIX = "automatic:"
        private const val TAG_PREFIX = "tags:"
        private val LAST_CALCULATION = longPreferencesKey("last_calculation")
        private val CACHE_VERSION = intPreferencesKey("app_group_cache_version")

        @Volatile
        private var instance: LauncherAppsRepository? = null

        fun get(context: Context): LauncherAppsRepository =
            instance ?: synchronized(this) {
                instance ?: LauncherAppsRepository(context.applicationContext).also { instance = it }
            }
    }
}

package com.ogtshadow.voidwisplauncher.apps

import java.text.Collator
import java.util.Locale

enum class AppGroupOverride(val storageId: String) {
    FREQUENT("frequent"),
    OTHER("other"),
    HIDDEN("hidden"),
    AUTO("auto");

    companion object {
        fun fromStorageId(storageId: String?): AppGroupOverride =
            entries.firstOrNull { it.storageId == storageId } ?: AUTO
    }
}

enum class AppGroup {
    FREQUENT,
    OTHER,
    HIDDEN
}

fun resolveAppGroup(
    override: AppGroupOverride?,
    usageAccessGranted: Boolean,
    isCurrentProfile: Boolean,
    automaticGroup: AppGroup?
): AppGroup {
    return when (override ?: AppGroupOverride.AUTO) {
        AppGroupOverride.FREQUENT -> AppGroup.FREQUENT
        AppGroupOverride.OTHER -> AppGroup.OTHER
        AppGroupOverride.HIDDEN -> AppGroup.HIDDEN
        AppGroupOverride.AUTO -> when {
            !usageAccessGranted -> AppGroup.FREQUENT
            !isCurrentProfile -> AppGroup.FREQUENT
            else -> automaticGroup ?: AppGroup.OTHER
        }
    }
}

fun resolveAutomaticAppGroup(
    lastTimeUsed: Long,
    firstInstallTime: Long,
    now: Long,
    recentUsageMillis: Long,
    recentInstallMillis: Long
): AppGroup =
    if (lastTimeUsed >= now - recentUsageMillis ||
        firstInstallTime >= now - recentInstallMillis
    ) {
        AppGroup.FREQUENT
    } else {
        AppGroup.OTHER
    }

fun shouldRecalculateAppGroups(
    usageAccessGranted: Boolean,
    cacheVersion: Int?,
    lastCalculationDay: Long?,
    today: Long
): Boolean =
    usageAccessGranted &&
        (cacheVersion != APP_GROUP_CACHE_VERSION || lastCalculationDay != today)

const val APP_GROUP_CACHE_VERSION = 1

fun partitionLauncherApps(
    apps: List<LauncherApp>,
    overrides: Map<String, AppGroupOverride>,
    automaticGroups: Map<String, AppGroup>,
    usageAccessGranted: Boolean,
    currentProfileSerial: Long
): Triple<List<LauncherApp>, List<LauncherApp>, List<LauncherApp>> {
    val frequent = mutableListOf<LauncherApp>()
    val other = mutableListOf<LauncherApp>()
    val hidden = mutableListOf<LauncherApp>()

    apps.forEach { app ->
        val override = overrides[app.stableKey] ?: AppGroupOverride.AUTO
        val group = resolveAppGroup(
            override = override,
            usageAccessGranted = usageAccessGranted,
            isCurrentProfile = app.profileSerial == currentProfileSerial,
            automaticGroup = automaticGroups[app.stableKey]
        )
        when (group) {
            AppGroup.FREQUENT -> frequent.add(app)
            AppGroup.OTHER -> other.add(app)
            AppGroup.HIDDEN -> hidden.add(app)
        }
    }

    return Triple(
        sortLauncherApps(frequent, LauncherApp::label, LauncherApp::stableKey),
        sortLauncherApps(other, LauncherApp::label, LauncherApp::stableKey),
        sortLauncherApps(hidden, LauncherApp::label, LauncherApp::stableKey)
    )
}

fun <T> sortLauncherApps(
    apps: List<T>,
    labelOf: (T) -> String,
    stableKeyOf: (T) -> String
): List<T> {
    val polishCollator = Collator.getInstance(Locale.forLanguageTag("pl-PL"))
    return apps.sortedWith { first, second ->
        val labelOrder = polishCollator.compare(labelOf(first), labelOf(second))
        if (labelOrder != 0) labelOrder else stableKeyOf(first).compareTo(stableKeyOf(second))
    }
}

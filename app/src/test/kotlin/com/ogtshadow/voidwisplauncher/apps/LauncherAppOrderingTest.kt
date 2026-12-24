package com.ogtshadow.voidwisplauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherAppOrderingTest {
    private data class App(val label: String, val key: String)

    @Test
    fun sortsUsingPolishAlphabetAndStableTieBreaker() {
        val apps = listOf(
            App("Żaba", "z"),
            App("Łódź", "l"),
            App("Aplikacja", "b"),
            App("Aplikacja", "a")
        )

        val result = sortLauncherApps(apps, App::label, App::key)

        assertEquals(listOf("a", "b", "l", "z"), result.map(App::key))
    }

    @Test
    fun manualOverridesAlwaysWin() {
        assertEquals(
            AppGroup.FREQUENT,
            resolveAppGroup(AppGroupOverride.FREQUENT, true, false, AppGroup.OTHER)
        )
        assertEquals(
            AppGroup.OTHER,
            resolveAppGroup(AppGroupOverride.OTHER, false, true, AppGroup.FREQUENT)
        )
        assertEquals(
            AppGroup.HIDDEN,
            resolveAppGroup(AppGroupOverride.HIDDEN, true, true, AppGroup.FREQUENT)
        )
    }

    @Test
    fun automaticGroupingUsesUsageOrFrequentFallback() {
        assertEquals(
            AppGroup.OTHER,
            resolveAppGroup(AppGroupOverride.AUTO, true, true, AppGroup.OTHER)
        )
        assertEquals(
            AppGroup.FREQUENT,
            resolveAppGroup(AppGroupOverride.AUTO, false, true, null)
        )
        assertEquals(
            AppGroup.FREQUENT,
            resolveAppGroup(AppGroupOverride.AUTO, true, false, AppGroup.OTHER)
        )
    }

    @Test
    fun ownLauncherPackageIsRecognizedExactly() {
        assertEquals(
            true,
            isOwnLauncherPackage("com.ogtshadow.voidwisplauncher", "com.ogtshadow.voidwisplauncher")
        )
        assertEquals(
            false,
            isOwnLauncherPackage("com.example.launcher", "com.ogtshadow.voidwisplauncher")
        )
    }
}

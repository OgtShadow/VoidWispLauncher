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
}

package com.ogtshadow.voidwisplauncher.baselineprofile

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.uiAutomator
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TARGET_PACKAGE = "com.ogtshadow.voidwisplauncher"

/** Nazwa znacznika z `AppsViewModel.buildSearchUiState`. */
private const val SEARCH_TRACE_SECTION = "voidwisp:search"

/** `launcher_action_weather` w zasobach aplikacji. */
private const val WEATHER_ROW = "Pogoda"

/** Trafienie, literówka, działanie, jednostki, godzina w mieście, dzień i prefiks wyszukiwarki. */
private val profiledQueries = listOf(
    "ustawienia",
    "ustawienai",
    "12*3",
    "20 km na mile",
    "godzina w Tokio",
    "jutro",
    "!w kot"
)

@RunWith(AndroidJUnit4::class)
class LauncherPerformanceTest {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartup() {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(StartupTimingMetric()),
            iterations = 10,
            startupMode = StartupMode.COLD,
            compilationMode = CompilationMode.None()
        ) {
            startActivityAndWait()
        }
    }

    @Test
    fun appListScrolling() {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 5,
            startupMode = StartupMode.WARM,
            compilationMode = CompilationMode.None(),
            setupBlock = { startActivityAndWait() }
        ) {
            uiAutomator {
                repeat(3) {
                    onElement { isScrollable }.fling(Direction.DOWN)
                    waitForStableInActiveWindow()
                }
            }
        }
    }

    /** Zwykłe pisanie: każdy znak daje trafienia wśród aplikacji. */
    @Test
    fun searchTypingMatch() = measureTyping("ustawienia")

    /** Najdroższa ścieżka: literówka, której nic nie pasuje dokładnie. */
    @Test
    fun searchTypingTypo() = measureTyping("ustawienai")

    @OptIn(ExperimentalMetricApi::class)
    private fun measureTyping(text: String) {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            // Wyniki liczą się poza głównym wątkiem, więc same klatki nie pokazałyby ich kosztu.
            metrics = listOf(
                FrameTimingMetric(),
                TraceSectionMetric(SEARCH_TRACE_SECTION, TraceSectionMetric.Mode.Average),
                TraceSectionMetric(SEARCH_TRACE_SECTION, TraceSectionMetric.Mode.Max)
            ),
            iterations = 5,
            startupMode = StartupMode.WARM,
            compilationMode = CompilationMode.Partial(),
            setupBlock = { startActivityAndWait() }
        ) {
            uiAutomator {
                val field = onElement { className == "android.widget.EditText" }
                field.click()
                for (length in 1..text.length) {
                    field.text = text.take(length)
                    waitForStableInActiveWindow()
                }
                field.text = ""
            }
        }
    }
}

@RunWith(AndroidJUnit4::class)
class LauncherBaselineProfileTest {
    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generateStartupProfile() {
        baselineProfileRule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = true,
            maxIterations = 5
        ) {
            pressHome()
            startActivityAndWait()
        }
    }

    @Test
    fun generateAppListProfile() {
        baselineProfileRule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = false,
            maxIterations = 5
        ) {
            pressHome()
            startActivityAndWait()
            uiAutomator {
                repeat(3) {
                    onElement { isScrollable }.fling(Direction.DOWN)
                    waitForStableInActiveWindow()
                }
            }
        }
    }

    /** Każdy rodzaj odpowiedzi paska, który działa bez zgód i bez danych z telefonu. */
    @Test
    fun generateSearchProfile() {
        baselineProfileRule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = false,
            maxIterations = 5
        ) {
            pressHome()
            startActivityAndWait()
            uiAutomator {
                val field = onElement { className == "android.widget.EditText" }
                field.click()
                profiledQueries.forEach { query ->
                    // Znak po znaku, bo tak działa prawdziwe pisanie: każdy znak to nowe wyniki.
                    for (length in 1..query.length) {
                        field.text = query.take(length)
                        waitForStableInActiveWindow()
                    }
                }
                field.text = ""
                waitForStableInActiveWindow()
            }
        }
    }

    /** Pogoda otwierana z paska: prefiks `>` daje pewny wiersz także obok aplikacji „Pogoda". */
    @Test
    fun generateWeatherProfile() {
        baselineProfileRule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = false,
            maxIterations = 5
        ) {
            pressHome()
            startActivityAndWait()
            uiAutomator {
                val field = onElement { className == "android.widget.EditText" }
                field.click()
                field.text = ">pogoda"
                onElement { text?.toString() == WEATHER_ROW }.click()
                waitForStableInActiveWindow()
            }
            // Home zamyka ekran pogody, więc następny przebieg znów zaczyna się od paska.
            pressHome()
        }
    }
}

package com.ogtshadow.voidwisplauncher.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Otwarcie panelu (0 — zwinięty, 1 — otwarty) po przesunięciu palca o [delta] pikseli. */
internal fun eventsPanelProgressAfterDrag(progress: Float, delta: Float, range: Float): Float =
    if (range <= 0f) progress else (progress + delta / range).coerceIn(0f, 1f)

/** W tym miejscu gestu zwykły widok widżetu ustępuje rzędowi z wydarzeniami. */
internal const val EVENTS_PANEL_SWITCH = 0.3f

/** Widoczność rzędu z wydarzeniami; pełna, zanim panel dojedzie do końca. */
internal fun eventsPanelContentAlpha(progress: Float): Float =
    ((progress - EVENTS_PANEL_SWITCH) / EVENTS_PANEL_SWITCH).coerceIn(0f, 1f)

/** Puszczenie w ruchu idzie w stronę ruchu, a bez rozpędu — tam, gdzie bliżej. */
internal fun eventsPanelOpensAfterDrag(
    progress: Float,
    velocity: Float,
    minimumVelocity: Float
): Boolean = when {
    velocity >= minimumVelocity -> true
    velocity <= -minimumVelocity -> false
    else -> progress >= 0.5f
}

/**
 * Góra widżetu. Zwinięty jest wyśrodkowany na [center]; otwarty podjeżdża tylko tyle, ile trzeba,
 * żeby zmieścić się nad oknem listy ([bottomLimit]), i nigdy ponad [margin].
 */
internal fun eventsPanelTop(
    progress: Float,
    collapsedHeight: Int,
    expandedHeight: Int,
    center: Int,
    bottomLimit: Int,
    margin: Int
): Int {
    val collapsedTop = (center - collapsedHeight / 2).coerceAtLeast(0)
    val expandedTop = minOf(collapsedTop, maxOf(bottomLimit - margin - expandedHeight, margin))
    return collapsedTop + ((expandedTop - collapsedTop) * progress).toInt()
}

/** Stan panelu z wydarzeniami; [progress] czytaj w fazie układu, bo zmienia się co klatkę. */
@Stable
internal class EventsPanelState(private val scope: CoroutineScope) {
    var progress by mutableFloatStateOf(0f)
        private set
    val isVisible by derivedStateOf { progress > 0f }

    /** Czy karta pokazuje już wydarzenia, a nie zwykły widok. */
    val showsEvents by derivedStateOf { progress >= EVENTS_PANEL_SWITCH }

    /** Droga palca od zwiniętego do otwartego; ustawia ją pomiar widżetu. */
    var dragRangePx = 0f
    private var animation: Job? = null

    fun drag(delta: Float) {
        animation?.cancel()
        progress = eventsPanelProgressAfterDrag(progress, delta, dragRangePx)
    }

    fun settle(velocity: Float, minimumVelocity: Float) =
        animateTo(eventsPanelOpensAfterDrag(progress, velocity, minimumVelocity))

    fun open() = animateTo(true)

    fun close() = animateTo(false)

    fun closeImmediately() {
        animation?.cancel()
        progress = 0f
    }

    private fun animateTo(open: Boolean) {
        animation?.cancel()
        animation = scope.launch {
            animate(
                initialValue = progress,
                targetValue = if (open) 1f else 0f,
                animationSpec = tween(LauncherMotion.normalMillis, easing = FastOutSlowInEasing)
            ) { value, _ -> progress = value }
        }
    }
}

@Composable
internal fun rememberEventsPanelState(): EventsPanelState {
    val scope = rememberCoroutineScope()
    return remember(scope) { EventsPanelState(scope) }
}

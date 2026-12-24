package com.ogtshadow.voidwisplauncher.home

internal fun appWindowExpansionAfterScroll(
    expansion: Float,
    range: Float,
    scrollDelta: Float,
    canScrollBackward: Boolean
): Float {
    val current = expansion.coerceIn(0f, range)
    if (scrollDelta > 0f && canScrollBackward) return current
    return (current - scrollDelta).coerceIn(0f, range)
}

internal fun appWindowScale(expansion: Float, range: Float, collapsedScale: Float): Float {
    val progress = if (range > 0f) (expansion / range).coerceIn(0f, 1f) else 1f
    return collapsedScale + (1f - collapsedScale) * progress
}

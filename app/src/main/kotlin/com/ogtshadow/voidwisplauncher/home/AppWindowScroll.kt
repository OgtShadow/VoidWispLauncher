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

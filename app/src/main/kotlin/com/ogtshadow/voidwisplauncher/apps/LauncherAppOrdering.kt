package com.ogtshadow.voidwisplauncher.apps

import java.text.Collator
import java.util.Locale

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

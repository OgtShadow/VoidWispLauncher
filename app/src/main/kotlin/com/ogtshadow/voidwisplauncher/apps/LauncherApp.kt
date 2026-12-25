package com.ogtshadow.voidwisplauncher.apps

import android.content.ComponentName
import android.content.pm.ApplicationInfo
import android.os.UserHandle
import java.util.Locale

private val polishLocale = Locale.forLanguageTag("pl-PL")

data class LauncherApp(
    val componentName: ComponentName,
    val user: UserHandle,
    val profileSerial: Long,
    val label: String,
    /** Kategoria z manifestu aplikacji (`ApplicationInfo.category`). */
    val category: Int = ApplicationInfo.CATEGORY_UNDEFINED
) {
    val stableKey: String
        get() = "${componentName.flattenToString()}@$profileSerial"

    val sectionLetter: String
        get() {
            val firstCharacter = label.trim().firstOrNull() ?: return "#"
            return if (firstCharacter.isLetter()) {
                firstCharacter.toString().uppercase(polishLocale)
            } else {
                "#"
            }
        }
}

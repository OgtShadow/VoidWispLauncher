package com.ogtshadow.voidwisplauncher.search

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ogtshadow.voidwisplauncher.R

/**
 * Jak sekcja wygląda na ekranie. Osobno od [SearchSection], żeby model wyników nie zależał od
 * zasobów; `when` bez `else` wymusza opisanie każdej nowej sekcji.
 */
@get:StringRes
val SearchSection.labelResource: Int
    get() = when (this) {
        SearchSection.ANSWERS -> R.string.search_section_answers
        SearchSection.APPS -> R.string.search_section_apps
        SearchSection.CONTACTS -> R.string.search_section_contacts
        SearchSection.CALENDAR -> R.string.search_section_calendar
        SearchSection.LAUNCHER -> R.string.search_section_launcher
        SearchSection.SHORTCUTS -> R.string.search_section_shortcuts
        SearchSection.SETTINGS -> R.string.search_section_settings
        SearchSection.ACTIONS -> R.string.search_section_actions
    }

/** Ikona sekcji w pasku kategorii — liniowa, z tego samego zestawu co ikony pogody. */
@get:DrawableRes
val SearchSection.iconResource: Int
    get() = when (this) {
        SearchSection.ANSWERS -> R.drawable.search_section_answers
        SearchSection.APPS -> R.drawable.search_section_apps
        SearchSection.CONTACTS -> R.drawable.search_section_contacts
        SearchSection.CALENDAR -> R.drawable.search_section_calendar
        SearchSection.LAUNCHER -> R.drawable.search_section_launcher
        SearchSection.SHORTCUTS -> R.drawable.search_section_shortcuts
        SearchSection.SETTINGS -> R.drawable.search_section_settings
        SearchSection.ACTIONS -> R.drawable.search_section_actions
    }

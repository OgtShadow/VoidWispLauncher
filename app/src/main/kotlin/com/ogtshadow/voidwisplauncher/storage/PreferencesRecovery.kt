package com.ogtshadow.voidwisplauncher.storage

import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences

/**
 * Uszkodzony plik ustawień (np. po nagłym wyłączeniu telefonu) zaczyna od nowa. Bez tego każdy
 * odczyt kończyłby się błędem aż do ręcznego wyczyszczenia danych — a to ekran główny telefonu.
 */
val startOverWhenCorrupted = ReplaceFileCorruptionHandler { exception ->
    Log.e("Preferences", "Corrupted preferences file replaced with an empty one", exception)
    emptyPreferences()
}

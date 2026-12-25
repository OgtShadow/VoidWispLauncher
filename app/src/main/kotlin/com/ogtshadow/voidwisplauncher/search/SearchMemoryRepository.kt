package com.ogtshadow.voidwisplauncher.search

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.searchMemoryDataStore by preferencesDataStore(name = "search_memory")

/** Czego pasek nauczył się o użytkowniku. */
data class SearchMemory(
    val choices: List<LearnedChoice> = emptyList()
) {
    val isEmpty: Boolean get() = choices.isEmpty()
}

/**
 * Pamięć paska: w procesie jako [memory], na dysku w osobnym magazynie, wykluczonym z kopii
 * zapasowej. Zapisy idą po kolei w tle, więc uruchomienie aplikacji na nic nie czeka.
 */
class SearchMemoryRepository(context: Context) {
    private val dataStore = context.applicationContext.searchMemoryDataStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var isLoaded = false
    private val _memory = MutableStateFlow(SearchMemory())
    val memory = _memory.asStateFlow()

    /** `false`, dopóki ustawienia się nie wczytają — do tego czasu niczego nie zapisujemy. */
    @Volatile
    private var isLearningEnabled = false

    init {
        change { it }
    }

    /** Wyłączenie od razu kasuje zapamiętane dane (`U8`). */
    fun setEnabled(learning: Boolean) {
        isLearningEnabled = learning
        change { memory -> if (learning) memory else memory.copy(choices = emptyList()) }
    }

    fun recordChoice(normalizedQuery: String, appKey: String) {
        if (!isLearningEnabled) return
        val now = System.currentTimeMillis()
        change { it.copy(choices = it.choices.withChoice(normalizedQuery, appKey, now)) }
    }

    fun clear() = change { SearchMemory() }

    private fun change(transform: (SearchMemory) -> SearchMemory) {
        scope.launch {
            mutex.withLock {
                try {
                    if (!isLoaded) {
                        val preferences = dataStore.data.first()
                        _memory.value = SearchMemory(
                            choices = decodeLearnedChoices(preferences[CHOICES])
                        )
                        isLoaded = true
                    }
                    val updated = transform(_memory.value)
                    if (updated == _memory.value) return@withLock
                    _memory.value = updated
                    dataStore.edit { preferences ->
                        if (updated.choices.isEmpty()) {
                            preferences.remove(CHOICES)
                        } else {
                            preferences[CHOICES] = encodeLearnedChoices(updated.choices)
                        }
                    }
                } catch (exception: IOException) {
                    // Pamięć paska to dodatek: bez niej wyniki są po prostu alfabetyczne.
                    Log.w(TAG, "Unable to access search memory", exception)
                }
            }
        }
    }

    private companion object {
        const val TAG = "SearchMemory"
        val CHOICES = stringPreferencesKey("learned_choices")
    }
}

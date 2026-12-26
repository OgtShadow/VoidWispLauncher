package com.ogtshadow.voidwisplauncher.search

import android.content.ContentResolver
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Prywatne dane dla paska trzymane w całości w pamięci procesu i przeładowywane po zmianach pod
 * [uri]. Nic nie trafia na dysk ani do logów — logujemy tylko liczności.
 *
 * Czyta wyłącznie, gdy [setActive] dostało `true` (przełącznik włączony i zgoda jest); wyłączenie
 * czyści pamięć i wyrejestrowuje obserwatora.
 */
class ObservedSource<T>(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
    private val tag: String,
    private val load: suspend () -> List<T>
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _items = MutableStateFlow<List<T>>(emptyList())
    val items: StateFlow<List<T>> = _items.asStateFlow()
    private val _isLoaded = MutableStateFlow(false)

    /** Czy pierwszy odczyt już się skończył; do tego czasu pusta lista nic nie znaczy. */
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    @Volatile
    var isActive = false
        private set
    private var reloadJob: Job? = null
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            // Synchronizacja konta potrafi wysłać serię zmian — przeładowujemy raz, po ciszy.
            scheduleReload(RELOAD_DEBOUNCE_MILLIS)
        }
    }

    /** Wołane z wątku głównego przy każdej zmianie przełącznika albo zgody. */
    fun setActive(active: Boolean) {
        if (active == isActive) return
        isActive = active
        if (active) {
            contentResolver.registerContentObserver(uri, true, observer)
            reload()
        } else {
            contentResolver.unregisterContentObserver(observer)
            reloadJob?.cancel()
            publish(emptyList())
        }
    }

    /** Czyta od nowa, gdy zmieniło się coś poza samymi danymi (np. dzień); z wątku głównego. */
    fun reload() {
        if (isActive) scheduleReload(delayMillis = 0)
    }

    fun close() {
        setActive(false)
        scope.cancel()
    }

    private fun scheduleReload(delayMillis: Long) {
        reloadJob?.cancel()
        reloadJob = scope.launch {
            delay(delayMillis)
            val loaded = try {
                load()
            } catch (exception: SecurityException) {
                // Zgodę odebrano między sprawdzeniem a odczytem; onResume wyłączy źródło.
                Log.w(tag, "Permission missing while loading", exception)
                emptyList()
            }
            ensureActive()
            publish(loaded)
            Log.d(tag, "Loaded ${loaded.size} items")
        }
    }

    /** Wyłączone źródło zawsze zostaje puste, nawet gdy odczyt skończył się chwilę po wyłączeniu. */
    private fun publish(loaded: List<T>) = synchronized(this) {
        _items.value = if (isActive) loaded else emptyList()
        _isLoaded.value = isActive
    }

    private companion object {
        const val RELOAD_DEBOUNCE_MILLIS = 500L
    }
}

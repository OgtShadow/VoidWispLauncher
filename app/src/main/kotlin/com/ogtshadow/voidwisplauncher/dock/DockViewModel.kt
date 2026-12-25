package com.ogtshadow.voidwisplauncher.dock

import android.app.Application
import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.apps.LauncherApp
import com.ogtshadow.voidwisplauncher.apps.LauncherAppsRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class DockUiState(
    val slots: List<LauncherApp?> = List(DOCK_SLOT_COUNT) { null },
    val icons: Map<String, Bitmap> = emptyMap(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class DockViewModel(application: Application) : AndroidViewModel(application) {
    private val dockRepository = DockRepository(application)
    private val appsRepository = LauncherAppsRepository.get(application)
    private val mutationMutex = Mutex()
    private val _uiState = MutableStateFlow(DockUiState())
    val uiState = _uiState.asStateFlow()
    private var storedSlotKeys: List<String?> = List(DOCK_SLOT_COUNT) { null }
    private var availableApps = emptyMap<String, LauncherApp>()
    private var hasStoredSlots = false
    private var hasLoadedApps = false
    private var iconLoadJob: Job? = null
    private var loadedApps: List<LauncherApp>? = null
    private var loadedPackagesRevision: Int? = null
    private val staleIconKeys = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            try {
                dockRepository.slotKeys.collect { slotKeys ->
                    storedSlotKeys = slotKeys
                    hasStoredSlots = true
                    reconcileSlots()
                }
            } catch (exception: IOException) {
                Log.e(TAG, "Unable to read dock layout", exception)
                showError(R.string.dock_storage_error)
            }
        }
    }

    /**
     * Synchronizuje dock z listą aplikacji. Ta sama lista i ta sama rewizja pakietów nie robią nic;
     * nowa rewizja (instalacja/aktualizacja/zmiana pakietu) oznacza wczytane ikony jako nieaktualne,
     * ale zostawia je na ekranie, dopóki nowe się nie wczytają — bez mignięcia placeholderem.
     */
    fun updateApps(apps: List<LauncherApp>, isLoading: Boolean, packagesRevision: Int) {
        if (isLoading) return
        val packagesChanged = packagesRevision != loadedPackagesRevision
        if (!packagesChanged && apps == loadedApps) return

        loadedApps = apps
        loadedPackagesRevision = packagesRevision
        availableApps = apps.associateBy(LauncherApp::stableKey)
        hasLoadedApps = true
        if (packagesChanged) {
            appsRepository.clearIconCache()
            staleIconKeys += _uiState.value.icons.keys
        }
        reconcileSlots()
    }

    fun placeApp(app: LauncherApp, targetSlot: Int) {
        mutateSlots { slots ->
            if (targetSlot !in slots.indices) {
                showError(R.string.dock_invalid_slot)
                return@mutateSlots false
            }
            if (!availableApps.containsKey(app.stableKey)) {
                showError(R.string.dock_app_unavailable)
                return@mutateSlots false
            }

            val updatedSlots = placeDockApp(slots, app.stableKey, targetSlot)
                ?: return@mutateSlots false
            updatedSlots.forEachIndexed { index, key -> slots[index] = key }
            true
        }
    }

    fun removeApp(slot: Int) {
        mutateSlots { slots ->
            if (slot !in slots.indices) {
                showError(R.string.dock_invalid_slot)
                return@mutateSlots false
            }
            val updatedSlots = removeDockApp(slots, slot) ?: return@mutateSlots false
            updatedSlots.forEachIndexed { index, key -> slots[index] = key }
            true
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun reconcileSlots() {
        if (!hasStoredSlots || !hasLoadedApps) return

        val reconciledKeys = reconcileDockSlots(storedSlotKeys, availableApps.keys)
        if (reconciledKeys != storedSlotKeys) {
            storedSlotKeys = reconciledKeys
            saveSlotKeys(reconciledKeys)
        }

        val slots = reconciledKeys.map { key -> key?.let(availableApps::get) }
        val activeKeys = reconciledKeys.filterNotNull().toSet()
        _uiState.update { current ->
            current.copy(
                slots = slots,
                icons = current.icons.filterKeys(activeKeys::contains),
                isLoading = false
            )
        }
        loadIcons(slots)
    }

    private fun mutateSlots(update: (MutableList<String?>) -> Boolean) {
        viewModelScope.launch {
            mutationMutex.withLock {
                if (!hasStoredSlots || !hasLoadedApps) {
                    showError(R.string.dock_not_ready)
                    return@withLock
                }

                val updatedSlots = storedSlotKeys.toMutableList()
                if (!update(updatedSlots) || updatedSlots == storedSlotKeys) return@withLock

                try {
                    dockRepository.saveSlots(updatedSlots)
                    storedSlotKeys = updatedSlots
                    reconcileSlots()
                } catch (exception: IOException) {
                    Log.e(TAG, "Unable to save dock layout", exception)
                    showError(R.string.dock_storage_error)
                }
            }
        }
    }

    private fun saveSlotKeys(slotKeys: List<String?>) {
        viewModelScope.launch {
            try {
                dockRepository.saveSlots(slotKeys)
            } catch (exception: IOException) {
                Log.e(TAG, "Unable to save reconciled dock layout", exception)
                showError(R.string.dock_storage_error)
            }
        }
    }

    private fun loadIcons(slots: List<LauncherApp?>) {
        val slotApps = slots.filterNotNull().associateBy(LauncherApp::stableKey)
        staleIconKeys.retainAll(slotApps.keys)
        val appsToLoad = dockIconKeysToLoad(
            slotKeys = slots.map { it?.stableKey },
            loadedIconKeys = _uiState.value.icons.keys,
            staleIconKeys = staleIconKeys
        ).mapNotNull(slotApps::get)
        iconLoadJob?.cancel()
        if (appsToLoad.isEmpty()) return

        iconLoadJob = viewModelScope.launch {
            appsToLoad.forEach { app ->
                try {
                    val icon = withContext(Dispatchers.IO) {
                        appsRepository.loadAppIcon(app)
                    }
                    staleIconKeys -= app.stableKey
                    _uiState.update { current ->
                        if (current.slots.any { it?.stableKey == app.stableKey }) {
                            current.copy(icons = current.icons + (app.stableKey to icon))
                        } else {
                            current
                        }
                    }
                } catch (exception: ActivityNotFoundException) {
                    Log.e(TAG, "Unable to find dock app ${app.stableKey}", exception)
                    showError(R.string.dock_icon_load_error)
                } catch (exception: SecurityException) {
                    Log.e(TAG, "Permission denied while loading ${app.stableKey} icon", exception)
                    showError(R.string.dock_icon_load_error)
                }
            }
        }
    }

    private fun showError(messageResource: Int) {
        val message = getApplication<Application>().getString(messageResource)
        _uiState.update { it.copy(errorMessage = message) }
    }

    private companion object {
        const val TAG = "DockViewModel"
    }
}

package com.ogtshadow.voidwisplauncher.dock

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ogtshadow.voidwisplauncher.storage.startOverWhenCorrupted
import kotlinx.coroutines.flow.map

const val DOCK_PAGE_COUNT = 3
const val DOCK_SLOTS_PER_PAGE = 5
const val DOCK_SLOT_COUNT = DOCK_PAGE_COUNT * DOCK_SLOTS_PER_PAGE

private val Context.dockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dock_layout",
    corruptionHandler = startOverWhenCorrupted
)

class DockRepository(context: Context) {
    private val dataStore = context.applicationContext.dockDataStore

    val slotKeys = dataStore.data.map { preferences ->
        List(DOCK_SLOT_COUNT) { index ->
            preferences[stringPreferencesKey(slotPreferenceName(index))]
        }
    }

    suspend fun saveSlots(slotKeys: List<String?>) {
        require(slotKeys.size == DOCK_SLOT_COUNT)
        dataStore.edit { preferences ->
            slotKeys.forEachIndexed { index, stableKey ->
                val preferenceKey = stringPreferencesKey(slotPreferenceName(index))
                if (stableKey == null) {
                    preferences.remove(preferenceKey)
                } else {
                    preferences[preferenceKey] = stableKey
                }
            }
        }
    }

    private fun slotPreferenceName(index: Int) = "slot_$index"
}

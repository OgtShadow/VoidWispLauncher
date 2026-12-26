package com.ogtshadow.voidwisplauncher.dock

fun placeDockApp(
    slots: List<String?>,
    appKey: String,
    targetSlot: Int
): List<String?>? {
    if (slots.size != DOCK_SLOT_COUNT || targetSlot !in slots.indices) return null
    val updatedSlots = slots.toMutableList()
    val sourceSlot = updatedSlots.indexOf(appKey)
    if (sourceSlot == targetSlot) return null

    if (sourceSlot >= 0) updatedSlots[sourceSlot] = updatedSlots[targetSlot]
    updatedSlots[targetSlot] = appKey
    return updatedSlots
}

fun removeDockApp(slots: List<String?>, slot: Int): List<String?>? {
    if (slots.size != DOCK_SLOT_COUNT || slot !in slots.indices || slots[slot] == null) {
        return null
    }
    return slots.toMutableList().also { it[slot] = null }
}

/**
 * Sloty do pokazania: aplikacja, której chwilowo nie ma (aktualizacja, wstrzymany profil służbowy,
 * nieudane wczytanie listy), zostawia puste miejsce. Zapisany układ się nie zmienia, więc po
 * powrocie aplikacja jest tam, gdzie była.
 */
fun visibleDockSlots(
    storedSlots: List<String?>,
    availableAppKeys: Set<String>
): List<String?> {
    require(storedSlots.size == DOCK_SLOT_COUNT)
    val seenKeys = mutableSetOf<String>()
    return storedSlots.map { key ->
        key?.takeIf { it in availableAppKeys && seenKeys.add(it) }
    }
}

/**
 * Klucze aplikacji z docka, których ikonę trzeba (ponownie) wczytać: jeszcze niewczytane albo
 * oznaczone jako nieaktualne po zmianie pakietu. Stara ikona zostaje na ekranie do czasu podmiany.
 */
fun dockIconKeysToLoad(
    slotKeys: List<String?>,
    loadedIconKeys: Set<String>,
    staleIconKeys: Set<String>
): List<String> = slotKeys.filterNotNull()
    .distinct()
    .filter { it !in loadedIconKeys || it in staleIconKeys }

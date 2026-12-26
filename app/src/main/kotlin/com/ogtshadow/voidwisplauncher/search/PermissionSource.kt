package com.ogtshadow.voidwisplauncher.search

import android.Manifest

/**
 * Prywatne dane, które pasek przeszukuje tylko po włączeniu w ustawieniach i za zgodą systemu.
 *
 * @param storageKey klucz przełącznika w `launcher_settings`.
 */
enum class PermissionSource(val permission: String, val storageKey: String) {
    CONTACTS(Manifest.permission.READ_CONTACTS, "contacts_search_enabled"),
    CALENDAR(Manifest.permission.READ_CALENDAR, "calendar_search_enabled")
}

/** Wynik ostatniej prośby o zgodę w tym procesie. */
enum class PermissionDenial {
    /** Nie było odmowy albo zgoda jest. */
    NONE,

    /** Odmowa, ale system pokaże okno jeszcze raz. */
    DENIED,

    /** System nie pokaże już okna — zostają ustawienia aplikacji Androida. */
    PERMANENTLY_DENIED
}

/** Co robi dotknięcie przełącznika źródła. */
enum class SourceToggleAction {
    DISABLE,
    ENABLE,
    REQUEST_PERMISSION,
    OPEN_APP_SETTINGS
}

/** Czy pasek ma czytać źródło. */
enum class SourceStatus {
    /** Przełącznik wyłączony. */
    OFF,

    /** Przełącznik włączony i zgoda jest. */
    ACTIVE,

    /** Przełącznik włączony, ale zgody nie ma (odmowa albo odebrana w systemie). */
    NEEDS_PERMISSION
}

data class SourceState(
    val enabled: Boolean = false,
    val permissionGranted: Boolean = false,
    val denial: PermissionDenial = PermissionDenial.NONE
) {
    val status: SourceStatus
        get() = when {
            !enabled -> SourceStatus.OFF
            permissionGranted -> SourceStatus.ACTIVE
            else -> SourceStatus.NEEDS_PERMISSION
        }

    /**
     * Włączony przełącznik zawsze się wyłącza — także gdy zgodę odebrano w systemie. Wyłączony
     * włącza się od razu tylko ze zgodą; bez niej pytamy, a gdy system już nie pyta, otwieramy
     * ustawienia aplikacji. Przełącznik zapisuje się jako włączony dopiero po udzieleniu zgody.
     */
    val toggleAction: SourceToggleAction
        get() = when {
            enabled -> SourceToggleAction.DISABLE
            permissionGranted -> SourceToggleAction.ENABLE
            denial == PermissionDenial.PERMANENTLY_DENIED -> SourceToggleAction.OPEN_APP_SETTINGS
            else -> SourceToggleAction.REQUEST_PERMISSION
        }

    /** Zgoda sprawdzona poza prośbą; jej brak nie mówi nic nowego o odmowie. */
    fun withPermission(granted: Boolean): SourceState = copy(
        permissionGranted = granted,
        denial = if (granted) PermissionDenial.NONE else denial
    )

    /**
     * Odpowiedź systemu na prośbę. [shouldShowRationale] po odmowie jest `false`, gdy system nie
     * pokaże już okna — wtedy jedyna droga to ustawienia aplikacji.
     */
    fun afterRequest(granted: Boolean, shouldShowRationale: Boolean): SourceState = copy(
        permissionGranted = granted,
        denial = when {
            granted -> PermissionDenial.NONE
            shouldShowRationale -> PermissionDenial.DENIED
            else -> PermissionDenial.PERMANENTLY_DENIED
        }
    )
}

package com.ogtshadow.voidwisplauncher.contacts

/** Wynik ostatniej prośby o zgodę na kontakty w tym procesie (`K9`, sekcja 3 planu). */
enum class ContactsPermissionDenial {
    /** Nie było odmowy albo zgoda jest. */
    NONE,

    /** Odmowa, ale system pokaże okno jeszcze raz. */
    DENIED,

    /** System nie pokaże już okna — zostają ustawienia aplikacji Androida. */
    PERMANENTLY_DENIED
}

/** Co robi dotknięcie przełącznika „Kontakty w wynikach”. */
enum class ContactsToggleAction {
    DISABLE,
    ENABLE,
    REQUEST_PERMISSION,
    OPEN_APP_SETTINGS
}

/**
 * Włączony przełącznik zawsze się wyłącza — także gdy zgodę odebrano w systemie. Wyłączony włącza
 * się od razu tylko ze zgodą; bez niej pytamy, a gdy system już nie pyta, otwieramy ustawienia
 * aplikacji. Przełącznik zapisuje się jako włączony dopiero po udzieleniu zgody.
 */
fun contactsToggleAction(
    enabled: Boolean,
    permissionGranted: Boolean,
    denial: ContactsPermissionDenial
): ContactsToggleAction = when {
    enabled -> ContactsToggleAction.DISABLE
    permissionGranted -> ContactsToggleAction.ENABLE
    denial == ContactsPermissionDenial.PERMANENTLY_DENIED -> ContactsToggleAction.OPEN_APP_SETTINGS
    else -> ContactsToggleAction.REQUEST_PERMISSION
}

/**
 * Odmowa po odpowiedzi systemu. [shouldShowRationale] po odmowie jest `false`, gdy system nie
 * pokaże już okna — wtedy jedyna droga to ustawienia aplikacji.
 */
fun contactsPermissionDenialAfterRequest(
    granted: Boolean,
    shouldShowRationale: Boolean
): ContactsPermissionDenial = when {
    granted -> ContactsPermissionDenial.NONE
    shouldShowRationale -> ContactsPermissionDenial.DENIED
    else -> ContactsPermissionDenial.PERMANENTLY_DENIED
}

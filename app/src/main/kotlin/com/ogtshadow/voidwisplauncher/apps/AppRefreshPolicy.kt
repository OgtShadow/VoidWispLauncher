package com.ogtshadow.voidwisplauncher.apps

/**
 * Czy powrót na ekran główny ma przeładować listę aplikacji.
 *
 * Instalacje, aktualizacje i odinstalowania przychodzą przez `LauncherApps.Callback`, więc przy
 * `onResume` przeładowanie jest potrzebne tylko wtedy, gdy mogło się zmienić coś, czego callback
 * nie zgłasza: uprawnienie dostępu do użycia (inne grupy) albo nowa doba UTC (ponowne przeliczenie
 * grup automatycznych). Brak udanego wczytania ([lastRefreshDay] == null) też wymusza ponowienie.
 */
fun shouldRefreshAppsOnResume(
    isLoading: Boolean,
    knownUsageAccess: Boolean,
    currentUsageAccess: Boolean,
    lastRefreshDay: Long?,
    today: Long
): Boolean {
    if (isLoading) return false
    return lastRefreshDay == null ||
        lastRefreshDay != today ||
        knownUsageAccess != currentUsageAccess
}

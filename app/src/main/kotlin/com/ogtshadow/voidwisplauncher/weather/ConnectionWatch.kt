package com.ogtshadow.voidwisplauncher.weather

/**
 * Wyłapuje chwilę powrotu internetu. System zgłasza zmiany sieci bardzo często (także samą siłę
 * sygnału), a pogodę warto pobrać tylko przy przejściu z braku internetu do działającego.
 */
class ConnectionWatch(private var online: Boolean) {
    /** @return `true` tylko wtedy, gdy internet właśnie wrócił. */
    fun update(isOnline: Boolean): Boolean {
        val returned = isOnline && !online
        online = isOnline
        return returned
    }
}

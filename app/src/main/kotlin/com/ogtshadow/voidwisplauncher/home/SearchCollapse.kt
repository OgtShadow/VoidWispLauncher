package com.ogtshadow.voidwisplauncher.home

internal enum class SearchCollapseStep {
    KEEP,

    /** Klawiatura schowała się na ekranie głównym: Wstecz, Enter, dotknięcie obok. */
    CLEAR,

    /**
     * Klawiaturę schowało okno nad paskiem (menu, wybór aplikacji, inna aplikacja), które właśnie
     * zniknęło. System może ją zaraz przywrócić, więc czyścimy dopiero, gdy tego nie zrobi.
     */
    CLEAR_IF_STILL_HIDDEN
}

/**
 * Rozpoznaje złożenie paska wyszukiwania po klawiaturze. Bez klawiatury ekranowej (np. z fizyczną)
 * nigdy nie zgłasza złożenia, bo inaczej kasowałoby każdy wpisany znak.
 */
internal class SearchCollapse {
    private var isOpen = false
    private var wasCovered = false

    fun update(keyboardVisible: Boolean, windowFocused: Boolean): SearchCollapseStep {
        if (keyboardVisible) {
            isOpen = true
            wasCovered = false
            return SearchCollapseStep.KEEP
        }
        if (!isOpen) return SearchCollapseStep.KEEP
        if (!windowFocused) {
            wasCovered = true
            return SearchCollapseStep.KEEP
        }
        return if (wasCovered) SearchCollapseStep.CLEAR_IF_STILL_HIDDEN else SearchCollapseStep.CLEAR
    }

    fun onCleared() {
        isOpen = false
        wasCovered = false
    }
}

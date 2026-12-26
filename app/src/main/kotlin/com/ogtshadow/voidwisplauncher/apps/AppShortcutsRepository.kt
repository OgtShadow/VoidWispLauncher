package com.ogtshadow.voidwisplauncher.apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.LauncherApps.ShortcutQuery
import android.content.pm.ShortcutInfo
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Skróty aplikacji dla paska (`B1`), w całości w pamięci procesu.
 *
 * System daje je tylko domyślnemu launcherowi. Komunikatory zmieniają skróty przy wiadomościach,
 * więc po zmianie czytamy tylko zmienione pakiety, a gdy launchera nie widać — dopiero po powrocie.
 *
 * Metody zmieniające stan wołaj z wątku głównego; [scope] musi na nim działać.
 */
class AppShortcutsRepository(context: Context, private val scope: CoroutineScope) {
    private val launcherApps =
        checkNotNull(context.applicationContext.getSystemService(LauncherApps::class.java))
    private val userManager =
        checkNotNull(context.applicationContext.getSystemService(UserManager::class.java))

    private val _shortcuts = MutableStateFlow<List<AppShortcut>>(emptyList())
    val shortcuts = _shortcuts.asStateFlow()

    private var isEnabled = false
    private var isVisible = false
    private var hasAccess = false
    private var needsFullLoad = true
    private var changedPackages = emptySet<ProfilePackage>()
    private var loadJob: Job? = null

    /** Przełącznik w ustawieniach; wyłączenie czyści pamięć. */
    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        update()
    }

    fun setVisible(visible: Boolean) {
        isVisible = visible
        update()
    }

    /** Rola domyślnego launchera mogła się zmienić poza aplikacją. */
    fun refreshAccess() {
        hasAccess = try {
            launcherApps.hasShortcutHostPermission()
        } catch (exception: IllegalStateException) {
            Log.w(TAG, "Unable to check shortcut access", exception)
            false
        }
        update()
    }

    fun onPackagesChanged(packages: Collection<ProfilePackage>) {
        changedPackages = changedPackages + packages
        update(RELOAD_DEBOUNCE_MILLIS)
    }

    fun launch(packageName: String, shortcutId: String, profileSerial: Long) {
        val user = userManager.getUserForSerialNumber(profileSerial)
            ?: throw ActivityNotFoundException("Profile is no longer available")
        try {
            launcherApps.startShortcut(packageName, shortcutId, null, null, user)
        } catch (exception: IllegalStateException) {
            // Profil wyłączony albo zablokowany: dla użytkownika to ten sam brak skrótu.
            throw ActivityNotFoundException("Profile is locked").apply { initCause(exception) }
        }
    }

    private fun update(delayMillis: Long = 0) {
        if (!isEnabled || !hasAccess) {
            loadJob?.cancel()
            _shortcuts.value = emptyList()
            needsFullLoad = true
            changedPackages = emptySet()
            return
        }
        if (!isVisible || (!needsFullLoad && changedPackages.isEmpty())) return
        loadJob?.cancel()
        // Znaczniki gasną dopiero po udanym odczycie, więc przerwany odczyt niczego nie gubi.
        loadJob = scope.launch {
            delay(delayMillis)
            if (needsFullLoad) loadAll() else reload(changedPackages)
        }
    }

    private suspend fun loadAll() {
        val perProfile = withContext(Dispatchers.IO) {
            launcherApps.profiles.map { user ->
                ensureActive()
                query(user, userManager.getSerialNumberForUser(user), packageName = null)
            }
        }
        _shortcuts.value = perProfile.flatMap { it.orEmpty() }
        // Zablokowany profil spróbujemy odczytać przy następnym powrocie na ekran.
        needsFullLoad = perProfile.any { it == null }
        changedPackages = emptySet()
        Log.d(TAG, "Loaded ${_shortcuts.value.size} shortcuts")
    }

    private suspend fun reload(packages: Set<ProfilePackage>) {
        val reloaded = withContext(Dispatchers.IO) {
            packages.flatMap { (packageName, profileSerial) ->
                ensureActive()
                userManager.getUserForSerialNumber(profileSerial)
                    ?.let { user -> query(user, profileSerial, packageName) }
                    .orEmpty()
            }
        }
        _shortcuts.value = _shortcuts.value.filterNot { it.profilePackage in packages } + reloaded
        changedPackages = changedPackages - packages
    }

    /** `null`, gdy profilu nie da się teraz odczytać. */
    private fun query(user: UserHandle, profileSerial: Long, packageName: String?): List<AppShortcut>? {
        val query = ShortcutQuery().setQueryFlags(
            ShortcutQuery.FLAG_MATCH_DYNAMIC or ShortcutQuery.FLAG_MATCH_MANIFEST
        )
        packageName?.let(query::setPackage)
        return try {
            launcherApps.getShortcuts(query, user).orEmpty()
                .filter { it.isEnabled && !it.isHiddenFromLaunchers() }
                .mapNotNull { it.toAppShortcut(profileSerial) }
        } catch (exception: IllegalStateException) {
            Log.w(TAG, "Shortcuts of a locked profile are unavailable", exception)
            null
        } catch (exception: SecurityException) {
            Log.w(TAG, "Shortcut access was lost", exception)
            null
        }
    }

    private fun ShortcutInfo.isHiddenFromLaunchers(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            isExcludedFromSurfaces(ShortcutInfo.SURFACE_LAUNCHER)

    private fun ShortcutInfo.toAppShortcut(profileSerial: Long): AppShortcut? {
        // Dłuższa nazwa mówi więcej („Zrób selfie" zamiast „Selfie"), a wiersz ma na nią miejsce.
        val labels = listOfNotNull(longLabel, shortLabel)
            .map { it.toString().trim() }
            .filter(String::isNotEmpty)
            .distinct()
        if (labels.isEmpty()) return null
        return AppShortcut(
            packageName = `package`,
            id = id,
            profileSerial = profileSerial,
            labels = labels,
            isStatic = isDeclaredInManifest,
            rank = rank
        )
    }

    private companion object {
        const val TAG = "AppShortcutsRepository"
        const val RELOAD_DEBOUNCE_MILLIS = 500L
    }
}

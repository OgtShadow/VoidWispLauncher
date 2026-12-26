package com.ogtshadow.voidwisplauncher.apps

/** Pakiet w konkretnym profilu; ta sama aplikacja w profilu służbowym zmienia się osobno. */
data class ProfilePackage(val packageName: String, val profileSerial: Long)

/** Pakiet z `LauncherApp.stableKey`, czyli `pakiet/aktywność@profil`; `null` dla innego tekstu. */
fun profilePackageOf(stableKey: String): ProfilePackage? {
    val packageName = stableKey.substringBefore('/', missingDelimiterValue = "")
    val profileSerial = stableKey.substringAfterLast('@', missingDelimiterValue = "").toLongOrNull()
    if (packageName.isEmpty() || profileSerial == null) return null
    return ProfilePackage(packageName, profileSerial)
}

/** Kolejna zmiana [packages]: licznik każdego z nich rośnie, reszta zostaje. */
fun Map<ProfilePackage, Int>.withChanged(
    packages: Collection<ProfilePackage>
): Map<ProfilePackage, Int> = this + packages.associateWith { (this[it] ?: 0) + 1 }

/**
 * Pakiety zmienione między dwiema migawkami. Porównanie liczników, a nie lista ostatnich zmian,
 * niczego nie gubi, gdy odbiorca przeskoczy kilka stanów naraz.
 */
fun changedPackages(
    previous: Map<ProfilePackage, Int>,
    current: Map<ProfilePackage, Int>
): Set<ProfilePackage> = current.filter { (key, revision) -> previous[key] != revision }.keys

/** Klucze aplikacji należących do [packages], np. do usunięcia ich ikon z pamięci. */
fun appKeysOf(stableKeys: Collection<String>, packages: Set<ProfilePackage>): Set<String> =
    if (packages.isEmpty()) emptySet() else stableKeys.filterTo(HashSet()) { profilePackageOf(it) in packages }

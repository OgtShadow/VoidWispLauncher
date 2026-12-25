package com.ogtshadow.voidwisplauncher.search

import android.icu.text.TimeZoneNames
import android.icu.util.ULocale
import java.time.ZoneId

private val polish = ULocale("pl", "PL")

private val cityRegions = setOf(
    "Africa", "America", "Antarctica", "Asia", "Atlantic", "Australia", "Europe", "Indian", "Pacific"
)

/**
 * Miasta świata z polskimi nazwami z danych systemu. Lista powstaje przy pierwszym pytaniu
 * o godzinę (kilkaset nazw), więc start launchera nic za nią nie płaci.
 */
class ZoneCityRepository {
    val cities: List<ZoneCity> by lazy {
        val names = TimeZoneNames.getInstance(polish)
        val zoneCities = ZoneId.getAvailableZoneIds()
            .filter { it.substringBefore('/') in cityRegions }
            .sorted()
            .map { zoneId ->
                ZoneCity(
                    name = names.getExemplarLocationName(zoneId)
                        ?: zoneId.substringAfterLast('/').replace('_', ' '),
                    zoneId = zoneId
                )
            }
        (additionalZoneCities + zoneCities).distinctBy(ZoneCity::words)
    }
}

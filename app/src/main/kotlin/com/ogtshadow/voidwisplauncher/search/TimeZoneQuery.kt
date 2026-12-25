package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.apps.normalizeAppSearchText
import com.ogtshadow.voidwisplauncher.apps.searchWords
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Miasto, o którego godzinę można zapytać. [words] to znormalizowane słowa nazwy. */
data class ZoneCity(val name: String, val zoneId: String) {
    val words: List<String> = searchWords(normalizeAppSearchText(name))
}

/** @param dayOffset o ile dni data w mieście różni się od naszej: -1, 0 albo 1. */
data class CityTime(val cityName: String, val time: String, val dayOffset: Int)

private val cityTimePattern = Regex(
    """(?:(?:ktora|jaka)\s+(?:jest\s+)?(?:teraz\s+)?)?(?:godzina|godz|czas)\s+(?:jest\s+)?(?:teraz\s+)?(?:we?\s+|na\s+)?(\S.*)"""
)
private const val MIN_CITY_QUERY_LENGTH = 3
private const val SHORT_NAME_LENGTH = 5
private const val MAX_ENDING_LENGTH = 3
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Miasto z pytania „godzina w Tokio" albo `null`, gdy to nie pytanie o godzinę (`O5`). */
fun cityOfTimeQuery(normalizedQuery: String): String? =
    cityTimePattern.matchEntire(normalizedQuery)?.groupValues?.get(1)?.trim()
        ?.takeIf { it.length >= MIN_CITY_QUERY_LENGTH }

/**
 * Miasto pasujące do wpisanej, także odmienionej nazwy (`Nowym Jorku` → Nowy Jork). Wygrywa
 * najdłuższy wspólny początek; przy remisie krótsza nazwa, a potem kolejność listy.
 */
fun findZoneCity(cities: List<ZoneCity>, normalizedCity: String): ZoneCity? {
    val queryWords = searchWords(normalizedCity)
    if (queryWords.isEmpty()) return null
    var best: ZoneCity? = null
    var bestScore = 0
    for (city in cities) {
        if (city.words.size != queryWords.size) continue
        val scores = city.words.indices.map { inflectedMatch(city.words[it], queryWords[it]) }
        if (scores.any { it == 0 }) continue
        val score = scores.sum() * 100 - city.words.sumOf(String::length)
        if (best == null || score > bestScore) {
            best = city
            bestScore = score
        }
    }
    return best
}

/** Długość wspólnego początku, gdy [query] może być odmianą [name]; inaczej 0. */
private fun inflectedMatch(name: String, query: String): Int {
    if (query.length > name.length + MAX_ENDING_LENGTH) return 0
    // Praga → Pradze, Ryga → Rydze: „g" wymienia się na „dz".
    val stem = if (name.endsWith("ga") && query.endsWith("dze")) query.dropLast(3) + "ga" else query
    val common = name.commonPrefixWith(stem).length
    val droppable = if (name.length <= SHORT_NAME_LENGTH) 1 else 2
    val required = maxOf(minOf(MIN_CITY_QUERY_LENGTH, name.length), name.length - droppable)
    return if (common >= required) common else 0
}

fun cityTimeAt(city: ZoneCity, now: Instant, homeZone: ZoneId): CityTime {
    val there = now.atZone(ZoneId.of(city.zoneId))
    val here = now.atZone(homeZone)
    return CityTime(
        cityName = city.name,
        time = timeFormatter.format(there),
        dayOffset = ChronoUnit.DAYS.between(here.toLocalDate(), there.toLocalDate()).toInt()
    )
}

/** Miasta, które nie są nazwą żadnej strefy, a łatwo o nie zapytać. */
val additionalZoneCities: List<ZoneCity> = listOf(
    "Europe/Warsaw" to "Kraków,Gdańsk,Wrocław,Poznań,Łódź,Katowice,Szczecin,Lublin,Polska",
    "Europe/London" to "Manchester,Edynburg,Liverpool,Anglia",
    "Europe/Berlin" to "Monachium,Hamburg,Frankfurt,Kolonia,Niemcy",
    "Europe/Paris" to "Lyon,Marsylia,Nicea,Francja",
    "Europe/Rome" to "Mediolan,Neapol,Wenecja,Florencja,Włochy",
    "Europe/Madrid" to "Barcelona,Sewilla,Walencja,Hiszpania",
    "Europe/Lisbon" to "Porto,Portugalia",
    "Europe/Zurich" to "Genewa,Szwajcaria",
    "Europe/Istanbul" to "Ankara,Antalya,Turcja",
    "Europe/Kyiv" to "Lwów,Odessa,Ukraina",
    "America/New_York" to "Boston,Miami,Waszyngton,Filadelfia,Atlanta",
    "America/Chicago" to "Houston,Dallas",
    "America/Los_Angeles" to "San Francisco,Seattle,Las Vegas,Kalifornia",
    "America/Sao_Paulo" to "Rio de Janeiro,Rio",
    "Africa/Johannesburg" to "Kapsztad",
    "Asia/Jerusalem" to "Tel Awiw,Izrael",
    "Asia/Dubai" to "Abu Zabi",
    "Asia/Kolkata" to "Bombaj,Delhi,Nowe Delhi,Bangalur,Indie",
    "Asia/Shanghai" to "Pekin,Chiny",
    "Asia/Tokyo" to "Osaka,Kioto,Japonia",
    "Asia/Seoul" to "Korea",
    "Asia/Makassar" to "Bali",
    "Pacific/Honolulu" to "Hawaje"
).flatMap { (zoneId, names) -> names.split(',').map { ZoneCity(it, zoneId) } }

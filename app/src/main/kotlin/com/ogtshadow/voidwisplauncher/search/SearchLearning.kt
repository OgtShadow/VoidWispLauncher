package com.ogtshadow.voidwisplauncher.search

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Ile razy po zapytaniu [query] wybrano aplikację [appKey]. */
data class LearnedChoice(
    val query: String,
    val appKey: String,
    val count: Int,
    val lastUsedMillis: Long
)

/** Jeden wybór może być przypadkiem, dwa to już nawyk (`R6`). */
private const val MIN_CHOICES_TO_PROMOTE = 2

/** Sufit licznika: stary nawyk da się przebić kilkoma nowymi wyborami, a nie setką. */
private const val MAX_CHOICE_COUNT = 5
private const val MAX_LEARNED_CHOICES = 200
private const val MAX_LEARNED_QUERY_LENGTH = 40

/** Zapamiętuje wybór; najdawniej używane pary wypadają po przekroczeniu limitu. */
fun List<LearnedChoice>.withChoice(
    normalizedQuery: String,
    appKey: String,
    nowMillis: Long
): List<LearnedChoice> {
    if (normalizedQuery.isEmpty() || normalizedQuery.length > MAX_LEARNED_QUERY_LENGTH) return this
    val previous = firstOrNull { it.query == normalizedQuery && it.appKey == appKey }
    val updated = LearnedChoice(
        query = normalizedQuery,
        appKey = appKey,
        count = minOf((previous?.count ?: 0) + 1, MAX_CHOICE_COUNT),
        lastUsedMillis = nowMillis
    )
    return (this - listOfNotNull(previous).toSet() + updated)
        .sortedByDescending(LearnedChoice::lastUsedMillis)
        .take(MAX_LEARNED_CHOICES)
}

/**
 * Aplikacje wybierane po tym zapytaniu, od najczęstszej (`U1`). Liczą się też wybory po dłuższych
 * zapytaniach zaczynających się tak samo, ale słabiej: nauka z `ga` pomaga już po `g`.
 */
fun List<LearnedChoice>.preferredApps(normalizedQuery: String): List<String> {
    if (normalizedQuery.isEmpty()) return emptyList()
    return filter { it.query.startsWith(normalizedQuery) }
        .groupBy(LearnedChoice::appKey)
        .filterValues { choices -> choices.sumOf(LearnedChoice::count) >= MIN_CHOICES_TO_PROMOTE }
        .entries
        .sortedWith(
            compareByDescending<Map.Entry<String, List<LearnedChoice>>> { (_, choices) ->
                choices.sumOf { if (it.query == normalizedQuery) it.count * 2 else it.count }
            }.thenByDescending { (_, choices) -> choices.maxOf(LearnedChoice::lastUsedMillis) }
        )
        .map { it.key }
}

/** Przenosi preferowane na początek; niczego nie dodaje ani nie usuwa (`U2`). */
fun <T> List<T>.promoted(preferredKeys: List<String>, keyOf: (T) -> String): List<T> {
    if (preferredKeys.isEmpty() || size < 2) return this
    val rank = preferredKeys.withIndex().associate { (index, key) -> key to index }
    return sortedBy { rank[keyOf(it)] ?: Int.MAX_VALUE }
}

fun encodeLearnedChoices(choices: List<LearnedChoice>): String {
    val array = JSONArray()
    choices.forEach { choice ->
        array.put(
            JSONObject()
                .put("query", choice.query)
                .put("app", choice.appKey)
                .put("count", choice.count)
                .put("used", choice.lastUsedMillis)
        )
    }
    return array.toString()
}

/** Uszkodzony zapis traktujemy jak pusty — to tylko podpowiedzi, da się nauczyć od nowa. */
fun decodeLearnedChoices(json: String?): List<LearnedChoice> = try {
    val array = JSONArray(json ?: "[]")
    List(array.length()) { index ->
        val entry = array.getJSONObject(index)
        LearnedChoice(
            query = entry.getString("query"),
            appKey = entry.getString("app"),
            count = entry.getInt("count"),
            lastUsedMillis = entry.getLong("used")
        )
    }
} catch (_: JSONException) {
    emptyList()
}

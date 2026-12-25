package com.ogtshadow.voidwisplauncher.search

import org.json.JSONArray
import org.json.JSONException

private const val MAX_HISTORY_SIZE = 10
private const val MAX_HISTORY_TEXT_LENGTH = 200

/** Ile ostatnich wyszukiwań mieści się w rzędzie pod pustym polem (`U6`). */
const val VISIBLE_HISTORY_SIZE = 5

/** Dokłada tekst na początek; to samo zapytanie (bez względu na wielkość liter) jest raz. */
fun List<String>.withHistoryEntry(text: String): List<String> {
    val entry = text.trim().take(MAX_HISTORY_TEXT_LENGTH)
    if (entry.isEmpty()) return this
    val key = SearchQuery.of(entry).normalized
    return (listOf(entry) + filterNot { SearchQuery.of(it).normalized == key }).take(MAX_HISTORY_SIZE)
}

/** Tekst ze schowka jako jednowierszowe zapytanie; `null`, gdy nie zostaje nic do szukania. */
fun queryFromClipboard(text: CharSequence): String? =
    text.trim().split(Regex("\\s+")).joinToString(" ").take(MAX_HISTORY_TEXT_LENGTH).ifEmpty { null }

fun encodeSearchHistory(history: List<String>): String = JSONArray(history).toString()

fun decodeSearchHistory(json: String?): List<String> = try {
    val array = JSONArray(json ?: "[]")
    List(array.length(), array::getString)
} catch (_: JSONException) {
    emptyList()
}

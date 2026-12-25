package com.ogtshadow.voidwisplauncher.search

import java.time.Instant
import java.time.ZoneId

/**
 * Sekcja „Odpowiedź" (Etap 12): pasek sam odpowiada na zapytanie. Zawsze najwyżej jedna odpowiedź,
 * najbliżej pola, żeby Enter ją kopiował.
 *
 * @param cities lista miast; wywoływana dopiero przy pytaniu o godzinę.
 * @param dayLabel „jutro”/„wczoraj” dla miasta z inną datą, `null` dla tego samego dnia.
 */
class AnswerSearchProvider(
    private val cities: () -> List<ZoneCity> = { emptyList() },
    private val dayLabel: (dayOffset: Int) -> String? = { null },
    private val now: () -> Instant = Instant::now,
    private val homeZone: () -> ZoneId = ZoneId::systemDefault
) : SearchProvider {
    override val section = SearchSection.ANSWERS

    override suspend fun search(query: SearchQuery): List<SearchResult> =
        listOfNotNull(
            calculatorAnswer(query) ?: conversionAnswer(query) ?: cityTimeAnswer(query)
        )

    private fun calculatorAnswer(query: SearchQuery): SearchResult? =
        calculate(query.raw)?.let { value ->
            val number = formatNumber(value)
            answer(title = "= ${number.display}", copyText = number.copy)
        }

    private fun conversionAnswer(query: SearchQuery): SearchResult? =
        convertUnits(query.normalized)?.let { converted ->
            val number = formatNumber(converted.value, CONVERSION_SIGNIFICANT_DIGITS)
            answer(title = "= ${number.display} ${converted.unitSymbol}", copyText = number.copy)
        }

    private fun cityTimeAnswer(query: SearchQuery): SearchResult? {
        val cityQuery = cityOfTimeQuery(query.normalized) ?: return null
        val city = findZoneCity(cities(), cityQuery) ?: return null
        val cityTime = cityTimeAt(city, now(), homeZone())
        return answer(
            title = cityTime.time,
            copyText = cityTime.time,
            subtitle = listOfNotNull(cityTime.cityName, dayLabel(cityTime.dayOffset)).joinToString(", ")
        )
    }

    private fun answer(title: String, copyText: String, subtitle: String? = null) = SearchResult(
        id = "answer",
        title = title,
        subtitle = subtitle,
        section = SearchSection.ANSWERS,
        payload = SearchResultPayload.Answer(copyText)
    )
}

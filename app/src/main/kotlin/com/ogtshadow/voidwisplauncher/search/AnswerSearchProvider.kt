package com.ogtshadow.voidwisplauncher.search

/**
 * Sekcja „Odpowiedź" (Etap 12): pasek sam odpowiada na zapytanie. Zawsze najwyżej jedna odpowiedź,
 * najbliżej pola, żeby Enter ją kopiował.
 */
class AnswerSearchProvider : SearchProvider {
    override val section = SearchSection.ANSWERS

    override suspend fun search(query: SearchQuery): List<SearchResult> =
        listOfNotNull(calculatorAnswer(query))

    private fun calculatorAnswer(query: SearchQuery): SearchResult? =
        calculate(query.raw)?.let { value ->
            val number = formatNumber(value)
            answer(title = "= ${number.display}", copyText = number.copy)
        }

    private fun answer(title: String, copyText: String, subtitle: String? = null) = SearchResult(
        id = "answer",
        title = title,
        subtitle = subtitle,
        section = SearchSection.ANSWERS,
        payload = SearchResultPayload.Answer(copyText)
    )
}

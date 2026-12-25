package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.contacts.NumberActionId
import com.ogtshadow.voidwisplauncher.contacts.PhoneQuery
import com.ogtshadow.voidwisplauncher.contacts.numberActionsFor
import com.ogtshadow.voidwisplauncher.contacts.phoneQueryOf

/** Teksty wierszy sekcji Kontakty; z zewnątrz, żeby dostawca dał się testować na JVM. */
data class ContactSearchTexts(
    val dialNumber: (number: String) -> String,
    val addContact: () -> String
)

/**
 * Dostawca sekcji Kontakty (docs/CONTACTS_PLAN.md). Czyta z pamięci, więc nie włącza wygaszania.
 *
 * Wiersze dla zapytania-numeru (`K11`) nie wymagają zgody na kontakty — nic nie czytają, tylko
 * otwierają aplikację telefonu albo okno nowego kontaktu.
 */
class ContactSearchProvider(
    private val texts: ContactSearchTexts
) : SearchProvider {
    override val section = SearchSection.CONTACTS

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        val phoneQuery = phoneQueryOf(query.raw) ?: return emptyList()
        return numberActionsFor(phoneQuery, contacts = emptyList()).map { action ->
            numberActionResult(action, phoneQuery)
        }
    }

    private fun numberActionResult(action: NumberActionId, phoneQuery: PhoneQuery) = when (action) {
        NumberActionId.DIAL -> SearchResult(
            id = "number:dial",
            title = texts.dialNumber(phoneQuery.display),
            subtitle = null,
            section = SearchSection.CONTACTS,
            payload = SearchResultPayload.DialNumber(phoneQuery.display)
        )

        NumberActionId.ADD_CONTACT -> SearchResult(
            id = "number:add",
            title = texts.addContact(),
            subtitle = null,
            section = SearchSection.CONTACTS,
            payload = SearchResultPayload.AddContact(number = phoneQuery.display, name = null)
        )
    }
}

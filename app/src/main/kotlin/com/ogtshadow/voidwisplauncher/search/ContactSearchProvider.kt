package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.contacts.AddContactRequest
import com.ogtshadow.voidwisplauncher.contacts.NumberActionId
import com.ogtshadow.voidwisplauncher.contacts.addContactRequestOf
import com.ogtshadow.voidwisplauncher.contacts.PhoneQuery
import com.ogtshadow.voidwisplauncher.contacts.numberActionsFor
import com.ogtshadow.voidwisplauncher.contacts.phoneQueryOf

/** Teksty wierszy sekcji Kontakty; z zewnątrz, żeby dostawca dał się testować na JVM. */
data class ContactSearchTexts(
    val dialNumber: (number: String) -> String,
    /** `name == null` → sam napis „Dodaj kontakt"; inaczej z imieniem do wpisania. */
    val addContact: (name: String?) -> String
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
        val phoneQuery = phoneQueryOf(query.raw)
        if (phoneQuery != null) {
            return numberActionsFor(phoneQuery, contacts = emptyList()).map { action ->
                numberActionResult(action, phoneQuery)
            }
        }
        // `K12`: „dodaj kontakt [imię]" — też bez zgody na kontakty.
        return listOfNotNull(addContactRequestOf(query.raw)?.let(::addContactByNameResult))
    }

    private fun addContactByNameResult(request: AddContactRequest) = SearchResult(
        id = "contact:add",
        title = texts.addContact(request.name),
        subtitle = null,
        section = SearchSection.CONTACTS,
        payload = SearchResultPayload.AddContact(number = null, name = request.name)
    )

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
            title = texts.addContact(null),
            subtitle = null,
            section = SearchSection.CONTACTS,
            payload = SearchResultPayload.AddContact(number = phoneQuery.display, name = null)
        )
    }
}

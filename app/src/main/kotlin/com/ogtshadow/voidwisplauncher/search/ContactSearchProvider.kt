package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.contacts.AddContactRequest
import com.ogtshadow.voidwisplauncher.contacts.CONTACT_RESULT_LIMIT
import com.ogtshadow.voidwisplauncher.contacts.ContactEntry
import com.ogtshadow.voidwisplauncher.contacts.NumberActionId
import com.ogtshadow.voidwisplauncher.contacts.PhoneQuery
import com.ogtshadow.voidwisplauncher.contacts.addContactRequestOf
import com.ogtshadow.voidwisplauncher.contacts.filterContactSearch
import com.ogtshadow.voidwisplauncher.contacts.filterContactsByNumber
import com.ogtshadow.voidwisplauncher.contacts.numberActionsFor
import com.ogtshadow.voidwisplauncher.contacts.phoneQueryOf

/** W trybie `@` kontakty nie dzielą miejsca z innymi sekcjami. */
private const val CONTACT_ONLY_RESULT_LIMIT = 30

/** Teksty wierszy sekcji Kontakty; z zewnątrz, żeby dostawca dał się testować na JVM. */
data class ContactSearchTexts(
    val dialNumber: (number: String) -> String,
    /** `name == null` → sam napis „Dodaj kontakt"; inaczej z imieniem do wpisania. */
    val addContact: (name: String?) -> String
)

/**
 * Dostawca sekcji Kontakty (docs/done/CONTACTS_PLAN.md). Czyta z pamięci, więc nie włącza wygaszania.
 *
 * @param contactsSource kontakty w pamięci; pusta lista, gdy wyszukiwanie kontaktów jest wyłączone
 *   albo brak zgody — wtedy zostają tylko wiersze akcji.
 *
 * Wiersze dla zapytania-numeru (`K11`) i `dodaj kontakt` (`K12`) nie wymagają zgody na kontakty —
 * nic nie czytają, tylko otwierają aplikację telefonu albo okno nowego kontaktu.
 */
class ContactSearchProvider(
    private val texts: ContactSearchTexts,
    private val contactsSource: () -> List<ContactEntry> = { emptyList() }
) : SearchProvider {
    override val section = SearchSection.CONTACTS

    override suspend fun search(query: SearchQuery): List<SearchResult> {
        val contacts = contactsSource()
        val limit = if (query.mode == SearchMode.CONTACTS) CONTACT_ONLY_RESULT_LIMIT else CONTACT_RESULT_LIMIT
        val phoneQuery = phoneQueryOf(query.raw)
        if (phoneQuery != null) {
            val matching = filterContactsByNumber(contacts, phoneQuery, limit).map(::contactResult)
            val actions = numberActionsFor(phoneQuery, contacts).map { action ->
                numberActionResult(action, phoneQuery)
            }
            return matching + actions
        }
        val matching = filterContactSearch(contacts, query.normalized, limit).map(::contactResult)
        // `K12`: „dodaj kontakt [imię]" — też bez zgody na kontakty.
        val addContact = addContactRequestOf(query.raw)?.let(::addContactByNameResult)
        return matching + listOfNotNull(addContact)
    }

    private fun contactResult(contact: ContactEntry) = SearchResult(
        id = "contact:${contact.lookupKey}",
        title = contact.displayName,
        subtitle = null,
        section = SearchSection.CONTACTS,
        payload = SearchResultPayload.Contact(
            id = contact.id,
            lookupKey = contact.lookupKey,
            hasPhoneNumber = contact.hasPhoneNumber
        )
    )

    // Prefiks inny niż `contact:`, żeby klucz wiersza nie zderzył się z `lookupKey` kontaktu.
    private fun addContactByNameResult(request: AddContactRequest) = SearchResult(
        id = "contact-action:add",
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

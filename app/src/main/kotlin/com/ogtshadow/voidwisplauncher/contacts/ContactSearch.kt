package com.ogtshadow.voidwisplauncher.contacts

import com.ogtshadow.voidwisplauncher.apps.AppSearchMatch
import com.ogtshadow.voidwisplauncher.apps.appSearchMatch
import com.ogtshadow.voidwisplauncher.apps.normalizeAppSearchText
import java.text.Collator
import java.util.Locale

/**
 * Kontakt w pamięci podręcznej paska (docs/CONTACTS_PLAN.md, `D1`). Trzymany wyłącznie w pamięci
 * procesu — nigdy na dysku.
 *
 * @param normalizedName nazwa po [normalizeAppSearchText], liczona raz przy ładowaniu.
 * @param phoneDigits numery jako same cyfry (po [phoneDigitsOf]), bez duplikatów.
 */
data class ContactEntry(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val normalizedName: String,
    val starred: Boolean,
    val phoneDigits: List<String>
) {
    val hasPhoneNumber: Boolean get() = phoneDigits.isNotEmpty()

    companion object {
        fun of(
            id: Long,
            lookupKey: String,
            displayName: String,
            starred: Boolean,
            phoneNumbers: List<String>
        ) = ContactEntry(
            id = id,
            lookupKey = lookupKey,
            displayName = displayName,
            normalizedName = normalizeAppSearchText(displayName.trim()),
            starred = starred,
            phoneDigits = phoneNumbers.map(::phoneDigitsOf).filter(String::isNotEmpty).distinct()
        )
    }
}

/** Ile kontaktów najwyżej trafia do wyników jednego zapytania. */
const val CONTACT_RESULT_LIMIT = 3

/** Jedna litera pasowałaby do połowy książki adresowej. */
private const val MIN_CONTACT_QUERY_LENGTH = 2

/**
 * Kontakty pasujące nazwą, tymi samymi poziomami co aplikacje — bez poziomu „skrót", który przy
 * setkach kontaktów daje za dużo szumu (`K2`). W obrębie poziomu: ulubione, potem alfabet (`K3`).
 */
fun filterContactSearch(
    contacts: List<ContactEntry>,
    normalizedQuery: String,
    limit: Int = CONTACT_RESULT_LIMIT
): List<ContactEntry> {
    if (normalizedQuery.length < MIN_CONTACT_QUERY_LENGTH) return emptyList()
    return rankContacts(contacts, limit) { contact ->
        appSearchMatch(contact.normalizedName, normalizedQuery)
            ?.takeIf { it != AppSearchMatch.ABBREVIATION }
            ?.ordinal
    }
}

/**
 * Wspólny ranking kontaktów: [tierOf] zwraca poziom dopasowania (mniejszy = lepszy) albo `null`,
 * gdy kontakt nie pasuje.
 */
internal fun rankContacts(
    contacts: List<ContactEntry>,
    limit: Int,
    tierOf: (ContactEntry) -> Int?
): List<ContactEntry> {
    val collator = Collator.getInstance(Locale.forLanguageTag("pl-PL"))
    return contacts
        .mapNotNull { contact -> tierOf(contact)?.let { tier -> contact to tier } }
        .sortedWith(
            compareBy<Pair<ContactEntry, Int>> { (_, tier) -> tier }
                .thenByDescending { (contact, _) -> contact.starred }
                .thenComparator { (first, _), (second, _) ->
                    collator.compare(first.displayName, second.displayName)
                }
                .thenBy { (contact, _) -> contact.id }
        )
        .take(limit)
        .map { (contact, _) -> contact }
}

/** Czy pasek ma czytać kontakty — jedno źródło dla ustawień i dostawcy. */
enum class ContactsSearchState {
    /** Przełącznik wyłączony. */
    OFF,

    /** Przełącznik włączony i zgoda jest. */
    ACTIVE,

    /** Przełącznik włączony, ale zgody nie ma (odmowa albo odebrana w systemie). */
    NEEDS_PERMISSION
}

fun contactsSearchState(enabled: Boolean, permissionGranted: Boolean): ContactsSearchState = when {
    !enabled -> ContactsSearchState.OFF
    permissionGranted -> ContactsSearchState.ACTIVE
    else -> ContactsSearchState.NEEDS_PERMISSION
}

/** Pozycje menu przytrzymania kontaktu (`K5`), w kolejności wyświetlania. */
enum class ContactActionId {
    CALL,
    MESSAGE,
    OPEN
}

fun contactActionsFor(hasPhoneNumber: Boolean): List<ContactActionId> =
    if (hasPhoneNumber) {
        listOf(ContactActionId.CALL, ContactActionId.MESSAGE, ContactActionId.OPEN)
    } else {
        listOf(ContactActionId.OPEN)
    }

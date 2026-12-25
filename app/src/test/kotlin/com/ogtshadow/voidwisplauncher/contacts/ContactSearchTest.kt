package com.ogtshadow.voidwisplauncher.contacts

import com.ogtshadow.voidwisplauncher.apps.normalizeAppSearchText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal fun contact(
    id: Long,
    name: String,
    starred: Boolean = false,
    phones: List<String> = emptyList()
) = ContactEntry.of(
    id = id,
    lookupKey = "key$id",
    displayName = name,
    starred = starred,
    phoneNumbers = phones
)

class ContactSearchTest {
    private val contacts = listOf(
        contact(1, "Jan Kowalski"),
        contact(2, "Anna Nowak"),
        contact(3, "Łukasz Żółw"),
        contact(4, "Janina Kowal", starred = true),
        contact(5, "Kowalczyk Jan")
    )

    private fun search(query: String) =
        filterContactSearch(contacts, normalizeAppSearchText(query.trim()), limit = 10)
            .map(ContactEntry::displayName)

    @Test
    fun matchesIgnoringPolishDiacritics() {
        assertEquals(listOf("Łukasz Żółw"), search("lukasz"))
        assertEquals(listOf("Łukasz Żółw"), search("ZOLW"))
    }

    @Test
    fun matchesWordPrefixAndInitials() {
        assertEquals(listOf("Anna Nowak"), search("nowak"))
        // „Jan Kowalski" zaczyna się od zapytania, „Janina Kowal" pasuje początkami słów.
        assertEquals(listOf("Jan Kowalski", "Janina Kowal"), search("jan k"))
        assertEquals("Anna Nowak", search("an").first())
        assertTrue("Jan Kowalski" in search("jk"))
    }

    @Test
    fun prefixBeatsWordPrefixAndStarredLeadsWithinATier() {
        // „kowal": początek nazwy dla Kowalczyka, początek słowa dla dwóch pozostałych.
        assertEquals(
            listOf("Kowalczyk Jan", "Janina Kowal", "Jan Kowalski"),
            search("kowal")
        )
    }

    @Test
    fun abbreviationTierIsNotUsedForContacts() {
        // „jnk" byłoby skrótem „Janina Kowal" w aplikacjach — w kontaktach to za dużo szumu.
        assertTrue(search("jnk").isEmpty())
    }

    @Test
    fun singleLetterGivesNothingAndLimitApplies() {
        assertTrue(search("j").isEmpty())
        assertEquals(
            2,
            filterContactSearch(contacts, "jan", limit = 2).size
        )
    }

    @Test
    fun entryNormalizesNameAndPhoneNumbersOnce() {
        val entry = contact(7, "  Żaneta ", phones = listOf("+48 600 100 200", "600-100-200", ""))

        assertEquals("zaneta", entry.normalizedName)
        assertEquals(listOf("600100200"), entry.phoneDigits)
        assertTrue(entry.hasPhoneNumber)
    }

    @Test
    fun searchStateCombinesToggleAndPermission() {
        assertEquals(ContactsSearchState.OFF, contactsSearchState(enabled = false, permissionGranted = true))
        assertEquals(ContactsSearchState.OFF, contactsSearchState(enabled = false, permissionGranted = false))
        assertEquals(ContactsSearchState.ACTIVE, contactsSearchState(enabled = true, permissionGranted = true))
        assertEquals(
            ContactsSearchState.NEEDS_PERMISSION,
            contactsSearchState(enabled = true, permissionGranted = false)
        )
    }

    @Test
    fun menuOffersCallAndSmsOnlyWithANumber() {
        assertEquals(
            listOf(ContactActionId.CALL, ContactActionId.MESSAGE, ContactActionId.OPEN),
            contactActionsFor(hasPhoneNumber = true)
        )
        assertEquals(listOf(ContactActionId.OPEN), contactActionsFor(hasPhoneNumber = false))
    }
}

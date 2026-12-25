package com.ogtshadow.voidwisplauncher.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddContactQueryTest {
    @Test
    fun phrasePrefixOffersAddContactWithoutName() {
        assertEquals(AddContactRequest(null), addContactRequestOf("dod"))
        assertEquals(AddContactRequest(null), addContactRequestOf("Dodaj kontakt"))
        assertEquals(AddContactRequest(null), addContactRequestOf("nowy k"))
        assertEquals(AddContactRequest(null), addContactRequestOf("kontakt"))
    }

    @Test
    fun textAfterPhraseBecomesTheNameInOriginalSpelling() {
        assertEquals(AddContactRequest("Jan Kowalski"), addContactRequestOf("dodaj kontakt Jan Kowalski"))
        assertEquals(AddContactRequest("Łucja"), addContactRequestOf("  Nowy   kontakt  Łucja "))
    }

    @Test
    fun unrelatedOrTooShortQueriesAreIgnored() {
        assertNull(addContactRequestOf("do"))
        assertNull(addContactRequestOf("notatki"))
        assertNull(addContactRequestOf("kontakty"))
        assertNull(addContactRequestOf("dodaj notatkę"))
        assertNull(addContactRequestOf(""))
    }
}

package com.ogtshadow.voidwisplauncher.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneQueryTest {
    @Test
    fun acceptsCommonPhoneFormats() {
        assertEquals("600100200", phoneQueryOf("600 100 200")?.digits)
        assertEquals("600100200", phoneQueryOf("600-100-200")?.digits)
        assertEquals("600100200", phoneQueryOf("+48 600 100 200")?.digits)
        assertEquals("221234567", phoneQueryOf("(22) 123 45 67")?.digits)
        assertEquals("600", phoneQueryOf(" 600 ")?.digits)
    }

    @Test
    fun keepsTypedTextForDisplay() {
        assertEquals("+48 600 100", phoneQueryOf("  +48 600 100 ")?.display)
    }

    @Test
    fun rejectsCalculatorExpressionsAndText() {
        assertNull(phoneQueryOf("2+2"))
        assertNull(phoneQueryOf("1920/16"))
        assertNull(phoneQueryOf("1.5"))
        assertNull(phoneQueryOf("2*3"))
        assertNull(phoneQueryOf("jan 600"))
        assertNull(phoneQueryOf(""))
    }

    @Test
    fun needsAtLeastThreeDigits() {
        assertNull(phoneQueryOf("60"))
        assertNull(phoneQueryOf("6-0"))
        assertNull(phoneQueryOf("+"))
    }

    @Test
    fun stripsHomeCountryCodeOnlyFromFullNumbers() {
        assertEquals("600100200", phoneDigitsOf("+48600100200"))
        assertEquals("600100200", phoneDigitsOf("0048 600 100 200"))
        // Krótkie „+48…" to jeszcze nie pełny numer — nie zgadujemy, gdzie kończy się prefiks.
        assertEquals("486", phoneDigitsOf("+486"))
        // Bez plusa „48" może być zwykłym początkiem numeru.
        assertEquals("48600100200", phoneDigitsOf("48600100200"))
        assertEquals("441234567890", phoneDigitsOf("+44 1234 567890"))
    }

    @Test
    fun numberMatchesPrefixBeforeContains() {
        val contacts = listOf(
            contact(1, "Zenon", phones = listOf("500 600 100")),
            contact(2, "Adam", phones = listOf("600 100 200")),
            contact(3, "Bez numeru"),
            contact(4, "Inny", phones = listOf("700 700 700"))
        )

        val result = filterContactsByNumber(contacts, phoneQueryOf("600")!!, limit = 10)

        assertEquals(listOf("Adam", "Zenon"), result.map(ContactEntry::displayName))
    }

    @Test
    fun numberSearchMatchesAcrossFormats() {
        val contacts = listOf(contact(1, "Adam", phones = listOf("+48 600-100-200")))

        assertEquals(1, filterContactsByNumber(contacts, phoneQueryOf("600 100 2")!!).size)
        assertEquals(1, filterContactsByNumber(contacts, phoneQueryOf("+48 600 100 200")!!).size)
    }

    @Test
    fun addContactIsHiddenOnlyForAnExactlySavedNumber() {
        val contacts = listOf(contact(1, "Adam", phones = listOf("600 100 200")))

        assertEquals(
            listOf(NumberActionId.DIAL, NumberActionId.ADD_CONTACT),
            numberActionsFor(phoneQueryOf("600 100")!!, contacts)
        )
        assertEquals(
            listOf(NumberActionId.DIAL),
            numberActionsFor(phoneQueryOf("+48 600 100 200")!!, contacts)
        )
        assertEquals(
            listOf(NumberActionId.DIAL, NumberActionId.ADD_CONTACT),
            numberActionsFor(phoneQueryOf("600 100 200")!!, emptyList())
        )
    }
}

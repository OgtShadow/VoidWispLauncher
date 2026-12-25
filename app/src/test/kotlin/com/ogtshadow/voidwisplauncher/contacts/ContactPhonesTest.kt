package com.ogtshadow.voidwisplauncher.contacts

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactPhonesTest {
    private val mobile = ContactPhone("600 100 200", "Komórka", superPrimary = false)
    private val home = ContactPhone("22 123 45 67", "Dom", superPrimary = false)
    private val work = ContactPhone("+48 500 000 000", "Praca", superPrimary = true)

    @Test
    fun superPrimaryComesFirstAndOthersKeepOrder() {
        assertEquals(listOf(work, mobile, home), orderedContactPhones(listOf(mobile, home, work)))
    }

    @Test
    fun sameNumberInDifferentFormatsIsShownOnce() {
        val sameMobile = ContactPhone("+48600100200", null, superPrimary = false)

        assertEquals(listOf(mobile), orderedContactPhones(listOf(mobile, sameMobile)))
    }

    @Test
    fun superPrimaryCopyWinsOverEarlierDuplicate() {
        val primaryCopy = ContactPhone("+48 600-100-200", "Komórka", superPrimary = true)

        assertEquals(listOf(primaryCopy), orderedContactPhones(listOf(mobile, primaryCopy)))
    }

    @Test
    fun numbersWithoutDigitsAreSkipped() {
        assertEquals(
            ContactNumberStep.None,
            contactNumberStep(listOf(ContactPhone("brak", null, superPrimary = false)))
        )
    }

    @Test
    fun stepDependsOnDistinctNumberCount() {
        assertEquals(ContactNumberStep.None, contactNumberStep(emptyList()))
        assertEquals(ContactNumberStep.Direct(mobile), contactNumberStep(listOf(mobile)))
        assertEquals(
            ContactNumberStep.Choose(listOf(work, mobile)),
            contactNumberStep(listOf(mobile, work))
        )
    }
}

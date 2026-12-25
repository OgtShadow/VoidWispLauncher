package com.ogtshadow.voidwisplauncher.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactSearchProviderTest {
    private val provider = ContactSearchProvider(
        texts = ContactSearchTexts(
            dialNumber = { number -> "dial $number" },
            addContact = { name -> if (name == null) "add" else "add $name" }
        )
    )

    @Test
    fun addContactPhraseOffersNamedAddContact() {
        val results = search("dodaj kontakt Jan Kowalski")

        assertEquals(listOf("contact:add"), results.map(SearchResult::id))
        assertEquals("add Jan Kowalski", results.single().title)
        assertEquals(
            SearchResultPayload.AddContact(number = null, name = "Jan Kowalski"),
            results.single().payload
        )
        assertEquals("add", search("nowy kon").single().title)
    }

    private fun search(raw: String) = runBlocking { provider.search(SearchQuery.of(raw)) }

    @Test
    fun numberQueryOffersDialAndAddContactWithoutPermission() {
        val results = search(" 600 100 ")

        assertEquals(listOf("number:dial", "number:add"), results.map(SearchResult::id))
        assertEquals("dial 600 100", results.first().title)
        assertEquals(SearchResultPayload.DialNumber("600 100"), results[0].payload)
        assertEquals(SearchResultPayload.AddContact(number = "600 100", name = null), results[1].payload)
        assertTrue(results.all { it.section == SearchSection.CONTACTS })
    }

    @Test
    fun otherQueriesGiveNothingWithoutContacts() {
        assertTrue(search("jan").isEmpty())
        assertTrue(search("2+2").isEmpty())
        assertTrue(search("60").isEmpty())
    }

    @Test
    fun providerIsNotSlow() {
        assertFalse(provider.isSlow)
    }

    @Test
    fun registryKeepsBothNumberRowsWithinTheSectionLimit() = runBlocking {
        val registry = SearchProviderRegistry(listOf(provider))

        assertEquals(2, registry.search(SearchQuery.of("600100200")).size)
    }
}

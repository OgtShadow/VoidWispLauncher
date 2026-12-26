package com.ogtshadow.voidwisplauncher.search

import com.ogtshadow.voidwisplauncher.contacts.ContactEntry
import com.ogtshadow.voidwisplauncher.contacts.contact
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactSearchProviderTest {
    private val texts = ContactSearchTexts(
        dialNumber = { number -> "dial $number" },
        addContact = { name -> if (name == null) "add" else "add $name" }
    )
    private val provider = ContactSearchProvider(texts = texts)

    private val contacts = listOf(
        contact(1, "Jan Kowalski", phones = listOf("+48 600 100 200")),
        contact(2, "Anna Nowak"),
        contact(3, "Janina Wiśniewska", starred = true, phones = listOf("600 999 000"))
    )
    private val providerWithContacts = ContactSearchProvider(texts = texts, contactsSource = { contacts })

    private fun search(raw: String, searchProvider: ContactSearchProvider = provider) =
        runBlocking { searchProvider.search(SearchQuery.of(raw)) }

    @Test
    fun addContactPhraseOffersNamedAddContact() {
        val results = search("dodaj kontakt Jan Kowalski")

        assertEquals(listOf("contact-action:add"), results.map(SearchResult::id))
        assertEquals("add Jan Kowalski", results.single().title)
        assertEquals(
            SearchResultPayload.AddContact(number = null, name = "Jan Kowalski"),
            results.single().payload
        )
        assertEquals("add", search("nowy kon").single().title)
    }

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
    fun nameQueryReturnsContactsWithIdsAndPayloads() {
        val results = search("jan", providerWithContacts)

        // Janina ma gwiazdkę, więc wygrywa w tym samym poziomie dopasowania.
        assertEquals(listOf("contact:key3", "contact:key1"), results.map(SearchResult::id))
        assertEquals("Janina Wiśniewska", results.first().title)
        assertEquals(
            SearchResultPayload.Contact(id = 1, lookupKey = "key1", hasPhoneNumber = true),
            results[1].payload
        )
        assertEquals(
            SearchResultPayload.Contact(id = 2, lookupKey = "key2", hasPhoneNumber = false),
            search("nowak", providerWithContacts).single().payload
        )
    }

    @Test
    fun numberQueryListsMatchingContactsBeforeActions() {
        val results = search("600 100", providerWithContacts)

        assertEquals(
            listOf("contact:key1", "number:dial", "number:add"),
            results.map(SearchResult::id)
        )
    }

    @Test
    fun savedNumberHidesAddContact() {
        val results = search("600100200", providerWithContacts)

        assertEquals(listOf("contact:key1", "number:dial"), results.map(SearchResult::id))
    }

    @Test
    fun emptySourceLeavesOnlyActionRows() {
        val disabled = ContactSearchProvider(texts = texts, contactsSource = { emptyList<ContactEntry>() })

        assertTrue(search("jan", disabled).isEmpty())
        assertEquals(listOf("number:dial", "number:add"), search("600100200", disabled).map(SearchResult::id))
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

    @Test
    fun registryKeepsActionRowsBelowFullContactResults() = runBlocking {
        val many = (1L..20L).map { contact(it, "Jan $it", phones = listOf("600 000 0${it.toString().padStart(2, '0')}")) }
        val registry = SearchProviderRegistry(
            listOf(ContactSearchProvider(texts = texts, contactsSource = { many }))
        )

        val ids = registry.search(SearchQuery.of("600 000")).map(SearchResult::id)

        assertEquals(17, ids.size)
        assertEquals(listOf("number:dial", "number:add"), ids.takeLast(2))
    }
}

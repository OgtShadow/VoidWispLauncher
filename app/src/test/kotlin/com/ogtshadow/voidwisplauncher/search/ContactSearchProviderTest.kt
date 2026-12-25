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
            addContact = { "add" }
        )
    )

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
    fun nonNumberQueriesGiveNothingYet() {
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

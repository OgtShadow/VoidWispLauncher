package com.ogtshadow.voidwisplauncher.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAddressTest {
    private fun url(raw: String) = webAddressOf(raw)?.url

    @Test
    fun bareDomainGetsHttps() {
        assertEquals("https://github.com", url("github.com"))
        assertEquals("https://github.com", url(" GitHub.com "))
        assertEquals("https://allegro.pl/moje?a=1#x", url("allegro.pl/moje?a=1#x"))
        assertEquals("https://www.onet.pl", url("www.onet.pl"))
        assertEquals("https://example.com:8080/a", url("example.com:8080/a"))
    }

    @Test
    fun explicitSchemeIsKept() {
        assertEquals("http://example.org/A", url("HTTP://example.org/A"))
        assertEquals("https://example.museum", url("https://example.museum"))
        assertEquals("http://192.168.0.1", url("http://192.168.0.1"))
        assertEquals("http://localhost:3000", url("http://localhost:3000"))
    }

    @Test
    fun unknownEndingNeedsSchemeOrWww() {
        listOf("notatki.md", "skrypt.sh", "main.kt", "www.onet", "www.pl").forEach { assertNull(it, url(it)) }
        assertEquals("https://www.example.md", url("www.example.md"))
    }

    @Test
    fun numbersAndOrdinaryTextAreNotAddresses() {
        listOf(
            "", "1.5", "v2.0", "192.168.0.1", "12.30", "mapy", "mapy google.com", "...", ".pl", "a..pl",
            "-a.pl", "https://", "http://300.1.1.1", "https://git", "example.com:99999", "example.com:"
        ).forEach { assertNull(it, url(it)) }
    }

    @Test
    fun emailIsNotAnAddressButPathMayContainAt() {
        assertNull(url("jan@firma.pl"))
        assertNull(url("https://bank.pl@example.com"))
        assertEquals("https://youtube.com/@kanal", url("youtube.com/@kanal"))
    }

    @Test
    fun otherSchemesAreOrdinaryText() {
        listOf("javascript:alert(1)", "file:///sdcard/a.pl", "intent://a.pl", "mailto:jan@a.pl", "tel:123")
            .forEach { assertNull(it, url(it)) }
    }

    @Test
    fun polishDomainIsEncoded() {
        assertEquals("https://xn--d-uga0v4h.pl/ąę", url("łódź.pl/ąę"))
        assertEquals("łódź.pl", webAddressOf("łódź.pl")?.display)
    }

    @Test
    fun providerAnswersOnlyWithoutPrefix() = runBlocking {
        val provider = WebAddressSearchProvider(titleOf = { "Otwórz $it" })

        val result = provider.search(SearchQuery.of("github.com")).single()

        assertEquals("Otwórz github.com", result.title)
        assertEquals(SearchSection.ACTIONS, result.section)
        assertEquals(SearchResultPayload.OpenUrl("https://github.com", "github.com"), result.payload)
        listOf("!w github.com", "?github.com", ">github.com", "@github.com", "=github.com").forEach {
            assertTrue(it, provider.search(SearchQuery.of(it)).isEmpty())
        }
    }
}

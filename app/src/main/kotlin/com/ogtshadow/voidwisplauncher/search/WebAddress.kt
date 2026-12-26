package com.ogtshadow.voidwisplauncher.search

import java.net.IDN

/**
 * Adres strony wpisany w pasek (`B8`).
 *
 * @param url pełny adres do otwarcia, z nazwą serwera zapisaną w ASCII.
 * @param display tekst tak, jak go wpisano.
 */
data class WebAddress(val url: String, val display: String)

/**
 * Końcówki uznawane bez `https://` i `www.`. Lista jest celowo krótka: wiele prawdziwych domen
 * to także rozszerzenia plików (`md`, `sh`, `zip`), a `notatki.md` nie jest adresem.
 */
private val knownTopLevelDomains = setOf(
    "pl", "com", "org", "net", "eu", "io", "dev", "app", "info", "gov", "edu", "ai", "co", "me", "tv",
    "de", "uk", "fr", "cz", "sk", "ua", "it", "es", "nl", "be", "at", "ch", "se", "no", "dk", "fi", "lt",
    "us", "ca", "biz", "shop", "store", "online", "site", "blog", "news", "cloud", "tech", "wiki", "xyz"
)

private val schemePattern = Regex("^(https?)://", RegexOption.IGNORE_CASE)
private val hostLabelPattern = Regex("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?")
private val namedTopLevelDomain = Regex("[a-z]{2,}|xn--[a-z0-9-]+")
private const val MAX_HOST_LENGTH = 253
private const val MAX_PORT = 65535

/**
 * Adres strony albo `null`, gdy tekst nim nie jest. Rozpoznaje tylko `http` i `https`; inne
 * schematy (`intent:`, `file:`, `javascript:`) to zwykły tekst.
 */
fun webAddressOf(raw: String): WebAddress? {
    val text = raw.trim()
    if (text.isEmpty() || text.any(Char::isWhitespace)) return null
    val scheme = schemePattern.find(text)
    val rest = text.substring(scheme?.value?.length ?: 0)

    val authority = rest.takeWhile { it != '/' && it != '?' && it != '#' }
    // `@` przed ścieżką to e-mail albo dane logowania; w ścieżce (`/@kanal`) jest w porządku.
    if ('@' in authority) return null
    val port = authority.substringAfter(':', missingDelimiterValue = "")
    if (':' in authority && (!port.all { it in '0'..'9' } || port.toIntOrNull() !in 1..MAX_PORT)) return null
    val host = asciiHost(authority.substringBefore(':')) ?: return null
    if (!isWebHost(host, hasScheme = scheme != null)) return null

    val portSuffix = if (port.isEmpty()) "" else ":$port"
    val schemeName = scheme?.groupValues?.get(1)?.lowercase() ?: "https"
    return WebAddress(
        url = "$schemeName://$host$portSuffix${rest.substring(authority.length)}",
        display = text
    )
}

/** `żółw.pl` → `xn--w-uga1v8h.pl`; `null` dla nazwy, której nie da się zapisać. */
private fun asciiHost(host: String): String? = try {
    IDN.toASCII(host).lowercase().takeIf { it.length in 1..MAX_HOST_LENGTH }
} catch (_: IllegalArgumentException) {
    null
}

private fun isWebHost(host: String, hasScheme: Boolean): Boolean {
    val labels = host.split('.')
    if (!labels.all(hostLabelPattern::matches)) return false
    val topLevelDomain = labels.last()
    return when {
        // Adres routera wygląda jak liczba, więc wymaga jawnego `http://`.
        labels.all { label -> label.all { it in '0'..'9' } } ->
            hasScheme && labels.size == 4 && labels.all { it.toInt() <= 255 }
        labels.size == 1 -> hasScheme && host == "localhost"
        topLevelDomain in knownTopLevelDomains -> labels.first() != "www" || labels.size > 2
        hasScheme || labels.first() == "www" && labels.size > 2 ->
            namedTopLevelDomain.matches(topLevelDomain)
        else -> false
    }
}

package com.udyne.browser.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddressResolverTest {
    @Test
    fun blankInputIsIgnored() = assertNull(AddressResolver.resolve("   "))

    @Test
    fun domainGetsHttps() =
        assertEquals("https://apple.com/a?b=1", AddressResolver.resolve(" apple.com/a?b=1 "))

    @Test
    fun explicitSchemeIsKept() =
        assertEquals("http://example.org", AddressResolver.resolve("http://example.org"))

    @Test
    fun localAddressIsNotSearched() =
        assertEquals("https://192.168.1.1:8080", AddressResolver.resolve("192.168.1.1:8080"))

    @Test
    fun wordsBecomeSearch() = assertEquals(
        "https://www.google.com/search?q=cuaca+hari+ini",
        AddressResolver.resolve("cuaca hari ini"),
    )

    @Test
    fun dangerousSchemeBecomesSearch() = assertEquals(
        "https://www.google.com/search?q=javascript%3Aalert%281%29",
        AddressResolver.resolve("javascript:alert(1)"),
    )

    @Test
    fun hostIsShortened() =
        assertEquals("example.org", AddressResolver.displayHost("https://www.example.org/x"))
}

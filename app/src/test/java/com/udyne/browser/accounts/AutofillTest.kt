package com.udyne.browser.accounts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutofillTest {
    private val list = listOf(
        Account(1, "contoh.id", "budi", "x"),
        Account(2, "https://www.lain.com/login", "ani", "y"),
        Account(3, "", "kosong", "z"),
    )

    @Test
    fun siteKeyStripsSchemePathPortAndWww() {
        assertEquals("example.com", Autofill.siteKey("https://www.Example.com:8080/a?b#c"))
        assertEquals("example.com", Autofill.siteKey("example.com"))
    }

    @Test
    fun matchesSameSiteAndSubdomainsOnly() {
        assertEquals(listOf(1L), Autofill.matching(list, "https://login.contoh.id/masuk").map { it.id })
        assertEquals(listOf(2L), Autofill.matching(list, "https://lain.com/").map { it.id })
        assertTrue(Autofill.matching(list, "https://notcontoh.id/").isEmpty())
        assertTrue(Autofill.matching(list, "").isEmpty())
    }

    @Test
    fun scriptEscapesCredentials() {
        val script = Autofill.script("a\"b", "p</script>\n")
        assertTrue(script.contains("\"a\\\"b\""))
        assertTrue(script.contains("\\u003c/script>\\n"))
        assertTrue(!script.contains("</script>"))
    }
}

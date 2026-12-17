package com.udyne.browser.userscript

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserScriptsTest {
    @Test
    fun wildcardHostMatchesSubdomainOnly() {
        assertTrue(UserScripts.matches("https://*.contoh.com/*", "https://a.contoh.com/x"))
        assertFalse(UserScripts.matches("https://*.contoh.com/*", "https://contoh.com/x"))
        assertFalse(UserScripts.matches("https://*.contoh.com/*", "https://contoh.com.evil.id/x"))
    }

    @Test
    fun anySchemeMatchesHttpAndHttps() {
        assertTrue(UserScripts.matches("*://contoh.com/*", "http://contoh.com/a"))
        assertTrue(UserScripts.matches("*://contoh.com/*", "https://contoh.com/"))
        assertFalse(UserScripts.matches("*://contoh.com/*", "ftp://contoh.com/"))
    }

    @Test
    fun dotsAreLiteral() = assertFalse(UserScripts.matches("https://a.b/*", "https://axb/y"))

    @Test
    fun headerIsParsed() {
        val code = "// ==UserScript==\n// @name  Tes\n// @match https://a.id/*\n// @include *://b.id/*\n// ==/UserScript==\nx()"
        val header = UserScripts.parseHeader(code)
        assertEquals("Tes", header.name)
        assertEquals(listOf("https://a.id/*", "*://b.id/*"), header.patterns)
    }

    @Test
    fun disabledOrPatternlessScriptsDoNotRun() {
        val on = UserScript(1, "a", "https://a.id/*", "x")
        val list = listOf(on, on.copy(id = 2, enabled = false), on.copy(id = 3, patterns = ""))
        assertEquals(listOf(on), UserScripts.applicable(list, "https://a.id/p"))
    }

    @Test
    fun codecKeepsMultilineCode() {
        val s = UserScript(4, "Nama\ttab", "a\nb", "alert(1)\n\tfoo", false)
        assertEquals(listOf(s), UserScripts.decode(UserScripts.encode(listOf(s))))
    }

    @Test
    fun scriptUrlsAreRecognised() {
        assertTrue(UserScripts.isScriptUrl("https://update.greasyfork.org/scripts/1/x.user.js"))
        assertTrue(UserScripts.isScriptUrl("https://a.id/x.USER.JS?v=2#h"))
        assertFalse(UserScripts.isScriptUrl("https://a.id/x.js"))
        assertFalse(UserScripts.isScriptUrl("file:///sdcard/x.user.js"))
    }

    @Test
    fun jsStringEscapesDangerousCharacters() {
        assertEquals("\"a\\\"b\\n\\u003c/script>\"", UserScripts.jsString("a\"b\n</script>"))
    }

    @Test
    fun wrapKeepsScriptNameInsideStringLiteral() {
        val code = UserScripts.wrap(UserScript(1, "x\"); evil(); (\"", "a", "run()"))
        assertTrue(code.contains("\"x\\\"); evil(); (\\\"\""))
        assertTrue(code.contains("run()"))
    }
}

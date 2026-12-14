package com.udyne.browser.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpPolicyTest {
    @Test
    fun plainHttpIsBlocked() = assertTrue(blocksHttp("http://a.com", false))

    @Test
    fun upperCaseSchemeIsBlocked() = assertTrue(blocksHttp("HTTP://a.com", false))

    @Test
    fun httpsPasses() = assertFalse(blocksHttp("https://a.com", false))

    @Test
    fun allowedHttpPasses() = assertFalse(blocksHttp("http://a.com", true))

    @Test
    fun lookalikeIsNotHttp() = assertFalse(blocksHttp("https://http.example", false))
}

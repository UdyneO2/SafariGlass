package com.udyne.browser.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowsingRulesTest {
    private fun step(
        hasPage: Boolean,
        canGoBack: Boolean = false,
        sinceLast: Long = 10_000,
        editing: Boolean = false,
        fullscreen: Boolean = false,
    ) = backStep(fullscreen, editing, hasPage, canGoBack, sinceLast)

    @Test
    fun backWalksHistoryThenHomeThenExitsOnSecondPress() {
        assertEquals(BackStep.PAGE_BACK, step(hasPage = true, canGoBack = true))
        assertEquals(BackStep.HOME, step(hasPage = true))
        assertEquals(BackStep.CONFIRM_EXIT, step(hasPage = false, canGoBack = true))
        assertEquals(BackStep.EXIT, step(hasPage = false, sinceLast = 500))
    }

    @Test
    fun editingAndFullscreenCloseFirst() {
        assertEquals(BackStep.LEAVE_FULLSCREEN, step(hasPage = true, fullscreen = true))
        assertEquals(BackStep.CANCEL_EDIT, step(hasPage = true, editing = true))
    }

    @Test
    fun searchUsesChosenEngine() {
        val url = AddressResolver.resolve("kopi susu", SearchEngine.DUCKDUCKGO)
        assertEquals("https://duckduckgo.com/?q=kopi+susu", url)
        assertTrue(AddressResolver.isSearch(url.orEmpty()))
        assertEquals("https://a.com", AddressResolver.resolve("a.com", SearchEngine.BING))
    }

    @Test
    fun userAgentFollowsChoiceAndDesktop() {
        val base = "Mozilla/5.0 (Linux; Android 14; X) Chrome/120 Mobile Safari/537.36"
        assertEquals(base, userAgent(AgentChoice.DEFAULT, "", base, desktop = false))
        assertEquals("Saya/1", userAgent(AgentChoice.CUSTOM, "Saya/1", base, desktop = false))
        assertEquals(base, userAgent(AgentChoice.CUSTOM, "  ", base, desktop = false))
        assertTrue("iPhone" in userAgent(AgentChoice.IPHONE, "", base, desktop = false))
        assertTrue("X11; Linux" in userAgent(AgentChoice.IPHONE, "", base, desktop = true))
    }

    @Test
    fun privacyScriptOnlyCoversEnabledOptions() {
        assertEquals("", privacyScript(doNotTrack = false, blockWebRtc = false))
        assertTrue("doNotTrack" in privacyScript(true, false))
        assertTrue("RTCPeerConnection" !in privacyScript(true, false))
        assertTrue("RTCPeerConnection" in privacyScript(false, true))
    }
}

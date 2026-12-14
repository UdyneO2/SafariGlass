package com.udyne.browser.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackerBlockerTest {
    private fun check(expected: Boolean, request: String?, page: String?) =
        assertEquals(expected, TrackerBlocker.isTracker(request, page))

    @Test
    fun subdomainOfTrackerIsBlocked() = check(true, "stats.g.doubleclick.net", "example.org")

    @Test
    fun lookalikeDomainIsAllowed() = check(false, "notdoubleclick.net", "example.org")

    @Test
    fun firstPartyIsAllowed() = check(false, "static.hotjar.com", "www.hotjar.com")

    @Test
    fun missingHostIsAllowed() = check(false, null, "example.org")

    @Test
    fun adNetworksAreBlocked() {
        check(true, "ads.pubmatic.com", "example.org")
        check(true, "x.popads.net", "example.org")
        check(true, "applovin.com", "example.org")
    }
}

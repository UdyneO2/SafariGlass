package com.udyne.browser.site

import org.junit.Assert.assertEquals
import org.junit.Test

class SitePoliciesTest {
    private val host = "example.org"
    private val camera = SitePermission.CAMERA

    @Test
    fun fallbackIsUsedWithoutSettings() =
        assertEquals(Policy.BLOCK, SitePolicies().resolve(SitePermission.POPUP, host))

    @Test
    fun siteSettingBeatsGlobalSetting() {
        val policies = SitePolicies()
            .with(camera, ALL_SITES, Policy.BLOCK)
            .with(camera, host, Policy.ALLOW)
        assertEquals(Policy.ALLOW, policies.resolve(camera, host))
        assertEquals(Policy.BLOCK, policies.resolve(camera, "other.org"))
    }

    @Test
    fun oneBlockedPermissionBlocksTheGroup() {
        val policies = SitePolicies().with(camera, host, Policy.BLOCK)
        val group = listOf(camera, SitePermission.MICROPHONE)
        assertEquals(Policy.BLOCK, policies.combined(group, host))
    }

    @Test
    fun settingsSurviveEncoding() {
        val policies = SitePolicies().with(camera, host, Policy.ALLOW)
        assertEquals(policies, SitePolicies.decode(policies.encode() + "rusak"))
    }

    @Test
    fun subdomainsShareASite() =
        assertEquals(true, SiteRules.sameSite("m.example.org", "www.example.org"))

    @Test
    fun countrySuffixDomainsDiffer() =
        assertEquals(false, SiteRules.sameSite("toko.co.id", "iklan.co.id"))
}

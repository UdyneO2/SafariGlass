package com.udyne.browser.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdRulesTest {
    private fun rules(vararg lines: String, generic: Boolean = false) =
        AdRules.parse(lines.asSequence(), generic)

    @Test
    fun hostRuleBlocksSubdomainsOnly() {
        val r = rules("||ads.example.com^")
        assertTrue(r.blocks("https://ads.example.com/x.js", "a.com"))
        assertTrue(r.blocks("https://cdn.ads.example.com/x.js", "a.com"))
        assertFalse(r.blocks("https://example.com/x.js", "a.com"))
        assertFalse(r.blocks("https://notads.example.com/", "a.com"))
    }

    @Test
    fun exceptionBeatsBlock() {
        val r = rules("||example.com^", "@@||ok.example.com^")
        assertTrue(r.blocks("https://example.com/a", null))
        assertFalse(r.blocks("https://ok.example.com/a", null))
    }

    @Test
    fun thirdPartyRuleSkipsSameSite() {
        val r = rules("||track.net^\$third-party")
        assertTrue(r.blocks("https://track.net/p", "news.com"))
        assertFalse(r.blocks("https://track.net/p", "track.net"))
        assertFalse(r.blocks("https://track.net/p", null))
    }

    @Test
    fun hostPathRuleMatchesPrefix() {
        val r = rules("||site.com/ads/")
        assertTrue(r.blocks("https://site.com/ads/banner.png", null))
        assertFalse(r.blocks("https://site.com/news/ads/", null))
    }

    @Test
    fun unsupportedOptionsAndRulesAreSkipped() {
        val r = rules("||a.com^\$domain=b.com", "||c.com^\$popup", "/banner/*/img^", "||d.com^")
        assertFalse(r.blocks("https://a.com/", null))
        assertFalse(r.blocks("https://c.com/", null))
        assertTrue(r.blocks("https://d.com/", null))
        assertEquals(1, r.size)
    }

    @Test
    fun genericRulesOnlyWhenAllowed() {
        assertFalse(rules("/pagead/").blocks("https://x.com/pagead/1", null))
        assertTrue(rules("/pagead/", generic = true).blocks("https://x.com/pagead/1", null))
    }

    @Test
    fun cosmeticRulesApplyPerHost() {
        val r = rules("##.ad", "news.com##.promo", "~skip.com##.zzz", "##.x:has-text(a)")
        val css = r.css("m.news.com")
        assertTrue(css.contains(".ad{display:none!important}"))
        assertTrue(css.contains(".promo{display:none!important}"))
        assertFalse(css.contains("zzz"))
        assertFalse(css.contains("has-text"))
        assertFalse(r.css("other.com").contains("promo"))
    }

    @Test
    fun nonHttpUrlsAreNeverBlocked() {
        assertFalse(rules("||a.com^").blocks("data:text/plain,a.com", null))
    }
}

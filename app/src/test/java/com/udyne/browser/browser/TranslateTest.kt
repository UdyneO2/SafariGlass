package com.udyne.browser.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslateTest {
    @Test
    fun hostBecomesTranslateGoogHost() {
        val url = Translate.url("https://en.my-site.co.uk/a/b?x=1#top", "id")!!
        assertTrue(url.startsWith("https://en-my--site-co-uk.translate.goog/a/b?x=1&_x_tr_sl=auto&_x_tr_tl=id"))
        assertTrue(url.endsWith("#top"))
    }

    @Test
    fun urlWithoutQueryStartsParamsWithQuestionMark() {
        assertTrue(Translate.url("https://a.com", "en")!!.contains(".translate.goog?_x_tr_sl=auto"))
    }

    @Test
    fun roundTripRestoresOriginal() {
        val page = "https://en.my-site.co.uk/a/b?x=1&y=2#top"
        assertEquals(page, Translate.original(Translate.url(page, "id")!!))
        assertEquals("https://a.com/", Translate.original(Translate.url("https://a.com/", "id")!!))
    }

    @Test
    fun unsupportedPagesReturnNull() {
        assertNull(Translate.url("file:///a.html", "id"))
        assertNull(Translate.url("https://a.com:8080/", "id"))
        assertNull(Translate.url("https://a-com.translate.goog/", "id"))
        assertNull(Translate.url("https://a.com/", ""))
        assertNull(Translate.original("https://a.com/"))
        assertFalse(Translate.isTranslated("https://a.com/"))
    }
}

package com.udyne.browser.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoLinkTest {
    @Test
    fun jsonStringIsDecoded() = assertEquals(
        "https://v.id/a.mp4?x=1&y=2",
        videoLink("\"https:\\/\\/v.id/a.mp4?x=1\\u0026y=2\""),
    )

    @Test
    fun blobAndEmptyAreRefused() {
        assertNull(videoLink("\"blob:https://v.id/123\""))
        assertNull(videoLink("\"\""))
        assertNull(videoLink("null"))
    }
}

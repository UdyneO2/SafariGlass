package com.udyne.browser.data

import com.udyne.browser.browser.AgentChoice
import com.udyne.browser.browser.SearchEngine

data class BrowsingPrefs(
    val doNotTrack: Boolean = false,
    val blockWebRtc: Boolean = false,
    val engine: SearchEngine = SearchEngine.GOOGLE,
    val agent: AgentChoice = AgentChoice.DEFAULT,
    val customAgent: String = "",
    /** Paket pemutar video luar; kosong berarti selalu bertanya. */
    val player: String = "",
)

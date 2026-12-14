package com.udyne.browser.browser

private const val DO_NOT_TRACK =
    "Object.defineProperty(Navigator.prototype,'doNotTrack',{get:()=>'1'});" +
        "Object.defineProperty(Navigator.prototype,'globalPrivacyControl',{get:()=>true});"

// WebView tidak punya setelan WebRTC, jadi antarmukanya disembunyikan dari halaman.
private const val NO_WEBRTC =
    "['RTCPeerConnection','webkitRTCPeerConnection','RTCDataChannel'].forEach(n=>" +
        "Object.defineProperty(window,n,{value:undefined,writable:false,configurable:false}));"

/** Skrip yang dijalankan sebelum skrip halaman; kosong bila tidak ada yang aktif. */
fun privacyScript(doNotTrack: Boolean, blockWebRtc: Boolean): String =
    (if (doNotTrack) DO_NOT_TRACK else "") + (if (blockWebRtc) NO_WEBRTC else "")

package com.udyne.browser.site

import com.udyne.browser.R

val SitePermission.label: Int
    get() = when (this) {
        SitePermission.JAVASCRIPT -> R.string.permission_javascript
        SitePermission.POPUP -> R.string.permission_popup
        SitePermission.REDIRECT -> R.string.permission_redirect
        SitePermission.EXTERNAL_APP -> R.string.permission_external
        SitePermission.LOCATION -> R.string.permission_location
        SitePermission.CAMERA -> R.string.permission_camera
        SitePermission.MICROPHONE -> R.string.permission_microphone
        SitePermission.DOWNLOAD -> R.string.permission_download
    }

val Policy.label: Int
    get() = when (this) {
        Policy.ASK -> R.string.ask
        Policy.ALLOW -> R.string.allow
        Policy.BLOCK -> R.string.block
    }

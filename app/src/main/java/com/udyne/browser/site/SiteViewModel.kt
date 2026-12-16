package com.udyne.browser.site

import android.app.Application
import android.content.pm.PackageManager
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.WebStorage
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.udyne.browser.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch

/** Keputusan izin yang dibutuhkan WebView. */
interface SiteGate {
    fun policy(permission: SitePermission, host: String?): Policy
    fun request(
        permissions: List<SitePermission>,
        host: String,
        detail: String,
        canRemember: Boolean = true,
        onResult: (Boolean) -> Unit,
    )
    fun withAndroidPermissions(request: AndroidRequest)
    fun cancelPrompts()
}

class SitePrompt(
    val permissions: List<SitePermission>,
    val host: String,
    val detail: String,
    val canRemember: Boolean,
    val respond: (Boolean) -> Unit,
)

/** [anyIsEnough] dipakai lokasi: izin perkiraan saja sudah cukup. */
class AndroidRequest(
    val names: List<String>,
    val anyIsEnough: Boolean,
    val respond: (Boolean) -> Unit,
)

class SiteViewModel(application: Application) : AndroidViewModel(application), SiteGate {
    private val settings = SettingsRepository(application)
    private val mutablePolicies = MutableStateFlow(SitePolicies())
    private val mutableDesktop = MutableStateFlow(false)
    private val mutablePrompt = MutableStateFlow<SitePrompt?>(null)
    private val mutableAndroid = MutableStateFlow<AndroidRequest?>(null)

    val policies = mutablePolicies.asStateFlow()
    val desktopMode = mutableDesktop.asStateFlow()
    val prompt = mutablePrompt.asStateFlow()
    val androidRequest = mutableAndroid.asStateFlow()

    init {
        viewModelScope.launch { settings.sitePolicies.collect { mutablePolicies.value = it } }
        viewModelScope.launch { settings.desktopMode.collect { mutableDesktop.value = it } }
    }

    override fun policy(permission: SitePermission, host: String?) =
        mutablePolicies.value.resolve(permission, host)

    override fun request(
        permissions: List<SitePermission>,
        host: String,
        detail: String,
        canRemember: Boolean,
        onResult: (Boolean) -> Unit,
    ) {
        when (mutablePolicies.value.combined(permissions, host)) {
            Policy.ALLOW -> onResult(true)
            Policy.BLOCK -> onResult(false)
            // Hanya satu dialog; permintaan beruntun ditolak agar tidak membanjiri.
            Policy.ASK -> if (mutablePrompt.value != null) {
                onResult(false)
            } else {
                mutablePrompt.value = SitePrompt(permissions, host, detail, canRemember, onResult)
            }
        }
    }

    fun answer(allow: Boolean, remember: Boolean) {
        val current = mutablePrompt.getAndUpdate { null } ?: return
        val policy = if (allow) Policy.ALLOW else Policy.BLOCK
        if (remember) current.permissions.forEach { set(it, current.host, policy) }
        current.respond(allow)
    }

    override fun withAndroidPermissions(request: AndroidRequest) {
        val granted = request.names.map {
            getApplication<Application>().checkSelfPermission(it) ==
                PackageManager.PERMISSION_GRANTED
        }
        val enough = if (request.anyIsEnough) granted.any { it } else granted.all { it }
        if (enough) request.respond(true) else mutableAndroid.value = request
    }

    fun androidResult(results: Map<String, Boolean>) {
        val current = mutableAndroid.getAndUpdate { null } ?: return
        val values = current.names.map { results[it] == true }
        current.respond(if (current.anyIsEnough) values.any { it } else values.all { it })
    }

    override fun cancelPrompts() {
        mutablePrompt.getAndUpdate { null }?.respond?.invoke(false)
        mutableAndroid.getAndUpdate { null }?.respond?.invoke(false)
    }

    fun set(permission: SitePermission, host: String, policy: Policy?) {
        mutablePolicies.value = mutablePolicies.value.with(permission, host, policy)
        viewModelScope.launch { settings.setSitePolicies(mutablePolicies.value) }
    }

    fun setDesktopMode(enabled: Boolean) {
        mutableDesktop.value = enabled
        viewModelScope.launch { settings.setDesktopMode(enabled) }
    }

    /** Menghapus cookie, penyimpanan web, dan semua izin yang tersimpan. */
    /** [permissions] juga mengembalikan semua izin situs ke bawaan. */
    fun clearData(permissions: Boolean) {
        CookieManager.getInstance().removeAllCookies(null)
        WebStorage.getInstance().deleteAllData()
        GeolocationPermissions.getInstance().clearAll()
        if (!permissions) return
        mutablePolicies.value = SitePolicies()
        viewModelScope.launch { settings.setSitePolicies(SitePolicies()) }
    }
}

package com.udyne.browser.browser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.udyne.browser.data.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BrowserState(
    val url: String = "",
    val progress: Int = 100,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val error: String? = null,
    val barCollapsed: Boolean = false,
    val textZoom: Int = 100,
    val blockTrackers: Boolean = true,
) {
    val isLoading: Boolean get() = progress < 100
    val isSecure: Boolean get() = url.startsWith("https://") && error == null
}

/** Kejadian dari WebView. */
interface BrowserEvents {
    fun onPageStarted(url: String)
    fun onProgress(progress: Int)
    fun onHistory(url: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onError(url: String, message: String)
    fun onBarCollapsed(collapsed: Boolean)
    fun isBlockingEnabled(): Boolean
    fun onTrackerBlocked()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application), BrowserEvents {
    private val settings = SettingsRepository(application)
    private val pendingBlocked = MutableStateFlow(0)
    private val mutableState = MutableStateFlow(BrowserState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            settings.blockingEnabled.collect { enabled ->
                mutableState.update { it.copy(blockTrackers = enabled) }
            }
        }
        viewModelScope.launch {
            // Ditulis berkelompok agar tidak menulis disk untuk tiap permintaan.
            pendingBlocked.collect {
                val count = pendingBlocked.getAndUpdate { 0 }
                if (count > 0) settings.addBlocked(count)
                delay(1_000)
            }
        }
    }

    override fun isBlockingEnabled(): Boolean = mutableState.value.blockTrackers

    override fun onTrackerBlocked() = pendingBlocked.update { it + 1 }

    fun toggleBlocking() {
        // State diubah dulu supaya muat ulang langsung memakai setelan baru.
        val enabled = !mutableState.value.blockTrackers
        mutableState.update { it.copy(blockTrackers = enabled) }
        viewModelScope.launch { settings.setBlockingEnabled(enabled) }
    }

    override fun onPageStarted(url: String) =
        mutableState.update { it.copy(url = url, error = null, barCollapsed = false) }

    override fun onProgress(progress: Int) =
        mutableState.update { it.copy(progress = progress) }

    override fun onHistory(url: String, canGoBack: Boolean, canGoForward: Boolean) =
        mutableState.update {
            it.copy(url = url, canGoBack = canGoBack, canGoForward = canGoForward)
        }

    override fun onError(url: String, message: String) =
        mutableState.update { it.copy(url = url, error = message, progress = 100) }

    override fun onBarCollapsed(collapsed: Boolean) =
        mutableState.update { it.copy(barCollapsed = collapsed) }

    fun changeTextZoom(delta: Int) =
        mutableState.update { it.copy(textZoom = (it.textZoom + delta).coerceIn(50, 200)) }
}

package com.udyne.browser.start

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.udyne.browser.data.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StartPageViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = SettingsRepository(application)

    val favoritesVisible = settings.favoritesVisible.asState(true)
    val privacyVisible = settings.privacyVisible.asState(true)
    val totalBlocked = settings.totalBlocked.asState(0)

    fun setFavoritesVisible(visible: Boolean) {
        viewModelScope.launch { settings.setFavoritesVisible(visible) }
    }

    fun setPrivacyVisible(visible: Boolean) {
        viewModelScope.launch { settings.setPrivacyVisible(visible) }
    }

    private fun <T> Flow<T>.asState(initial: T) =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)
}

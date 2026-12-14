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
    val favorites = settings.favorites.asState(emptyList())

    fun setFavoritesVisible(visible: Boolean) {
        viewModelScope.launch { settings.setFavoritesVisible(visible) }
    }

    fun setPrivacyVisible(visible: Boolean) {
        viewModelScope.launch { settings.setPrivacyVisible(visible) }
    }

    /** [old] null berarti menambah. URL yang sama tidak diduplikasi. */
    fun save(old: Favorite?, new: Favorite) = edit { list ->
        if (old != null && old.icon != new.icon) Icons.delete(getApplication(), old.icon)
        when {
            old != null -> list.map { if (it == old) new else it }
            list.any { it.url == new.url } -> list
            else -> list + new
        }
    }

    fun remove(favorite: Favorite) = edit {
        Icons.delete(getApplication(), favorite.icon)
        it - favorite
    }

    fun move(favorite: Favorite, offset: Int) = edit { list ->
        val from = list.indexOf(favorite)
        val to = from + offset
        if (from < 0 || to !in list.indices) list
        else list.toMutableList().apply { add(to, removeAt(from)) }
    }

    private fun edit(change: (List<Favorite>) -> List<Favorite>) {
        viewModelScope.launch { settings.editFavorites(change) }
    }

    private fun <T> Flow<T>.asState(initial: T) =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)
}

package com.udyne.browser.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.udyne.browser.R
import com.udyne.browser.data.BarPosition
import com.udyne.browser.ui.components.rememberAppearance
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Menu "AA" gaya iOS: sudut membulat, baris ringkas, ikon di kanan. */
@Composable
fun PageMenu(info: MenuInfo, actions: BrowserActions) {
    var open by rememberSaveable { mutableStateOf(false) }
    val choose: (() -> Unit) -> Unit = { action ->
        open = false
        action()
    }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(32.fdp)) {
            Icon(
                painterResource(R.drawable.ic_text_size),
                stringResource(R.string.page_settings),
                Modifier.size(20.fdp),
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(14.fdp),
            containerColor = barColors.card,
            shadowElevation = 12.fdp,
            modifier = Modifier.width(250.fdp),
        ) {
            ZoomRow(info.textZoom, actions.zoom)
            MenuRows(info, actions, choose)
        }
    }
}

@Composable
private fun MenuRows(info: MenuInfo, actions: BrowserActions, choose: (() -> Unit) -> Unit) {
    // Gaya Ringkas tidak punya toolbar, jadi tombolnya pindah ke sini.
    if (rememberAppearance().barPosition == BarPosition.COMPACT) {
        MenuRow(R.string.tabs, R.drawable.ic_tabs) { choose(actions.showTabs) }
        MenuRow(R.string.new_tab, R.drawable.ic_plus) { choose(actions.newTab) }
        if (info.hasPage) MenuRow(R.string.share, R.drawable.ic_share) { choose(actions.share) }
    }
    if (info.hasPage) {
        MenuRow(R.string.add_favorite, R.drawable.ic_star) { choose(actions.addFavorite) }
        MenuRow(R.string.fullscreen, R.drawable.ic_hide_bar) { choose(actions.collapse) }
    }
    MenuRow(R.string.pages, R.drawable.ic_bookmarks) { choose(actions.showBookmarks) }
    MenuRow(R.string.downloads, R.drawable.ic_download) { choose(actions.openDownloads) }
    if (info.hasPage) {
        MenuRow(R.string.download_many, R.drawable.ic_download) { choose(actions.downloadMany) }
        MenuRow(R.string.save_page, R.drawable.ic_download) { choose(actions.savePage) }
        MenuRow(R.string.external_player, R.drawable.ic_share) { choose(actions.playExternal) }
        MenuRow(
            if (info.translated) R.string.show_original else R.string.translate_page,
            R.drawable.ic_globe,
            info.translated,
        ) { choose(actions.translate) }
        MenuRow(R.string.picture_in_picture, R.drawable.ic_desktop) { choose(actions.pip) }
        MenuRow(R.string.media_sources, R.drawable.ic_download) { choose(actions.showMedia) }
        MenuRow(R.string.find_in_page, R.drawable.ic_search) { choose(actions.findInPage) }
        MenuRow(R.string.reader_mode, R.drawable.ic_bookmarks) { choose(actions.reader) }
        MenuRow(R.string.fill_account, R.drawable.ic_lock) { choose(actions.fillAccount) }
    }
    MenuRow(R.string.desktop_site, R.drawable.ic_desktop, info.desktop) {
        choose(actions.toggleDesktop)
    }
    MenuRow(R.string.tracker_blocker, R.drawable.ic_shield, info.blocking) {
        choose(actions.toggleBlocking)
    }
    MenuRow(R.string.settings, R.drawable.ic_settings) { choose(actions.openSettings) }
}

@Composable
private fun ZoomRow(zoom: Int, onZoom: (Int) -> Unit) {
    Row(Modifier.height(44.fdp), verticalAlignment = Alignment.CenterVertically) {
        ZoomButton("A", small = true, Modifier.weight(1f)) { onZoom(-10) }
        Text("$zoom%", Modifier.padding(horizontal = 12.fdp))
        ZoomButton("A", small = false, Modifier.weight(1f)) { onZoom(10) }
    }
}

@Composable
private fun ZoomButton(label: String, small: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val description = stringResource(if (small) R.string.text_smaller else R.string.text_larger)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClickLabel = description, onClick = onClick),
    ) {
        Text(label, fontSize = if (small) 14.sp else 22.sp)
    }
}

/** [checked] menampilkan centang di depan ikon untuk pilihan yang aktif. */
@Composable
private fun MenuRow(label: Int, icon: Int, checked: Boolean = false, onClick: () -> Unit) {
    HorizontalDivider(thickness = 1.fdp / 2, color = barColors.separator)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .height(44.fdp)
            .padding(horizontal = 16.fdp),
    ) {
        Text(stringResource(label), Modifier.weight(1f), maxLines = 1)
        if (checked) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.fdp))
        Spacer(Modifier.width(10.fdp))
        Icon(painterResource(icon), null, Modifier.size(18.fdp))
    }
}

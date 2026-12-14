package com.udyne.browser.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.udyne.browser.R
import com.udyne.browser.ui.components.dotPattern
import com.udyne.browser.tabs.PrivateProfile
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

@Composable
fun StartPage(
    isPrivate: Boolean,
    onOpen: (String) -> Unit,
    onShowAll: () -> Unit,
    viewModel: StartPageViewModel = viewModel(),
) {
    var customizing by rememberSaveable { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .dotPattern()
            .verticalScroll(rememberScrollState()),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.fdp),
            modifier = Modifier
                .widthIn(max = 600.fdp)
                .fillMaxWidth()
                .padding(horizontal = 16.fdp, vertical = 48.fdp),
        ) {
            if (isPrivate) PrivateNotice()
            Sections(isPrivate, onOpen, onShowAll, viewModel)
            EditButton { customizing = true }
        }
    }
    if (customizing) StartPageCustomizer(viewModel) { customizing = false }
}

@Composable
private fun Sections(
    isPrivate: Boolean,
    onOpen: (String) -> Unit,
    onShowAll: () -> Unit,
    viewModel: StartPageViewModel,
) {
    val showFavorites by viewModel.favoritesVisible.collectAsStateWithLifecycle()
    val showPrivacy by viewModel.privacyVisible.collectAsStateWithLifecycle()
    val blocked by viewModel.totalBlocked.collectAsStateWithLifecycle()
    if (showFavorites) Favorites(isPrivate, onOpen, onShowAll, viewModel)
    if (showPrivacy && !isPrivate) PrivacyReport(blocked)
    if (!showFavorites && !showPrivacy) {
        Text(stringResource(R.string.start_empty), textAlign = TextAlign.Center)
    }
}

@Composable
private fun StartPageCustomizer(viewModel: StartPageViewModel, onClose: () -> Unit) {
    val showFavorites by viewModel.favoritesVisible.collectAsStateWithLifecycle()
    val showPrivacy by viewModel.privacyVisible.collectAsStateWithLifecycle()
    CustomizeSheet(
        favorites = SectionToggle(showFavorites, viewModel::setFavoritesVisible),
        privacy = SectionToggle(showPrivacy, viewModel::setPrivacyVisible),
        onClose = onClose,
    )
}

/** Frame 1:6484: kotak penjelasan mode private. */
@Composable
private fun PrivateNotice() {
    Surface(
        shape = RoundedCornerShape(10.fdp),
        color = barColors.pill,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.fdp),
            modifier = Modifier.padding(horizontal = 16.fdp, vertical = 24.fdp),
        ) {
            Text(
                stringResource(R.string.private_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = stringResource(
                    if (PrivateProfile.supported) R.string.private_body
                    else R.string.private_body_shared,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun EditButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(30.fdp),
        color = barColors.pill,
        contentColor = Color.White,
    ) {
        Text(
            text = stringResource(R.string.edit),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 24.fdp, vertical = 12.fdp),
        )
    }
}

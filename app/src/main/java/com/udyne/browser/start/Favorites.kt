package com.udyne.browser.start

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import com.udyne.browser.R
import com.udyne.browser.ui.theme.fdp

@Composable
fun Favorites(onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.fdp)) {
        Text(stringResource(R.string.favorites), style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DefaultFavorites.forEach { favorite ->
                FavoriteTile(favorite) { onOpen(favorite.url) }
            }
        }
    }
}

@Composable
private fun FavoriteTile(favorite: Favorite, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.fdp),
        modifier = Modifier.width(72.fdp).clickable(role = Role.Button, onClick = onClick),
    ) {
        Surface(
            shape = RoundedCornerShape(8.fdp),
            color = Color(favorite.tint),
            shadowElevation = 4.fdp,
            modifier = Modifier.size(64.fdp),
        ) {
            Box(Modifier.clearAndSetSemantics {}, Alignment.Center) {
                Text(
                    text = favorite.title.take(1),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
            }
        }
        Text(
            text = favorite.title,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

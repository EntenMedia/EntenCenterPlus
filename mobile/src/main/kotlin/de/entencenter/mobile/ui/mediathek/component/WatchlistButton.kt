package de.entencenter.mobile.ui.mediathek.component

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.MediaItem

@Composable
fun WatchlistButton(
    mediaItem: MediaItem,
    isWatchlisted: Boolean = mediaItem.isWatchlisted,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val contentColor = LocalContentColor.current
    val starColor = if (isWatchlisted) MaterialTheme.colorScheme.secondary else contentColor

    IconButton(
        onClick = { if (enabled) onToggle() },
        modifier = modifier.size(44.dp),
        enabled = enabled
    ) {
        Icon(
            imageVector = if (isWatchlisted) Star else StarOutline,
            contentDescription = if (isWatchlisted) {
                "Aus Watchlist entfernen"
            } else {
                "Zur Watchlist hinzufügen"
            },
            tint = starColor
        )
    }
}

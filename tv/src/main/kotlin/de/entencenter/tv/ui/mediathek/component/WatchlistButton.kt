package de.entencenter.tv.ui.mediathek.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.MediaItem

@Composable
fun WatchlistButton(
    mediaItem: MediaItem,
    isWatchlisted: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }

    val icon = if (isWatchlisted) Icons.Default.Check else Icons.Default.Add
    val label = if (isWatchlisted) "Aus Watchlist entfernen" else "Zur Watchlist hinzufügen"
    val contentDescription = "$label für ${mediaItem.displayTitle}"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                enabled = true,
                onClick = onToggle,
                role = Role.Checkbox
            )
            .focusRequester(focusRequester),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = onToggle,
            modifier = Modifier.padding(vertical = 4.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (isWatchlisted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
            )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isWatchlisted) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

package de.entencenter.mobile.ui.preview.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable.clickable
import androidx.compose.foundation.clip
import androidx.compose.foundation.gestures.longClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.image.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.core.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.CachedMediaItem
import java.util.Date

@Composable
fun ImageItemCard(
    imageItem: CachedMediaItem,
    thumbnail: ImageBitmap? = null,
    onClick: (CachedMediaItem) -> Unit = {},
    onLongClick: (CachedMediaItem) -> Unit = {},
    onMenuAction: (CachedMediaItem, String) -> Unit = { _, _ -> },
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }

    val cardModifier = modifier
        .clickable { onClick(imageItem) }
        .longClickable {
            onLongClick(imageItem)
            menuOpen = true
        }
        .border(
            if (isSelected) 2.dp else 0.dp,
            Color(0xFF03A9F4),
            RoundedCornerShape(8.dp)
        )

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFE3F2FD) else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        imageBitmap = thumbnail,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.foundation.layout.ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = imageItem.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = androidx.compose.foundation.layout.Overflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = formatFileSize(imageItem.size) + "  •  " + formatDate(imageItem.lastModified),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.foundation.layout.Overflow.Ellipsis
            )
        }
    }

    DropdownMenu(
        expanded = menuOpen,
        onDismissRequest = { menuOpen = false }
    ) {
        DropdownMenuItem(
            text = { Text(text = "Öffnen") },
            onClick = { menuOpen = false; onMenuAction(imageItem, "open") }
        )
        DropdownMenuItem(
            text = { Text(text = "Teilen") },
            onClick = { menuOpen = false; onMenuAction(imageItem, "share") }
        )
        DropdownMenuItem(
            text = { Text(text = "Als Favorit markieren") },
            onClick = { menuOpen = false; onMenuAction(imageItem, "favorite") }
        )
        DropdownMenuItem(
            text = { Text(text = "Herunterladen") },
            onClick = { menuOpen = false; onMenuAction(imageItem, "download") }
        )
        DropdownMenuItem(
            text = { Text(text = "Löschen", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.error)) },
            onClick = { menuOpen = false; onMenuAction(imageItem, "delete") }
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        bytes < 1024L * 1024L * 1024L -> "${bytes / 1024L / 1024L} MB"
        else -> "${bytes / 1024L / 1024L / 1024L} GB"
    }
}

private fun formatDate(millis: Long): String {
    return Date(millis).toString()
}

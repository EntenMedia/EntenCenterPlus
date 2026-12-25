package de.entencenter.mobile.ui.preview.component

import androidx.compose.foundation.align
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ImageItem(
    val id: String,
    val name: String,
    val uri: String,
    val size: Long,
    val mimeType: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val dateAdded: Long = System.currentTimeMillis()
)

@Composable
fun GalleryGrid(
    items: List<ImageItem>,
    onImageClick: (ImageItem) -> Unit,
    onImageLongClick: ((ImageItem) -> Unit)? = null,
    selectedIds: Set<String> = emptySet(),
    onImageToggle: ((String) -> Unit)? = null,
    columnCount: Int? = null,
    crossAxisSpacing: Dp = 8.dp,
    mainAxisSpacing: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    itemSize: Dp = 160.dp,
    modifier: Modifier = Modifier
) {
    val columns = columnCount ?: calculateColumnCount(LocalConfiguration.current.screenWidthDp)

    LazyVerticalGrid(
        modifier = modifier,
        columns = GridCells.Fixed(columns),
        verticalArrangement = Arrangement.spacedBy(mainAxisSpacing),
        horizontalArrangement = Arrangement.spacedBy(crossAxisSpacing),
        contentPadding = contentPadding
    ) {
        items(items = items, key = { it.id }) { imageItem ->
            val isSelected = selectedIds.contains(imageItem.id)
            GalleryImageItem(
                imageItem = imageItem,
                isSelected = isSelected,
                onClick = { onImageClick(imageItem) },
                onLongClick = { onImageLongClick?.invoke(imageItem) },
                onToggle = { onImageToggle?.invoke(imageItem.id) },
                itemSize = itemSize
            )
        }
    }
}

@Composable
private fun GalleryImageItem(
    imageItem: ImageItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onToggle: (() -> Unit)? = null,
    itemSize: Dp = 160.dp
) {
    val selectionEnabled = onToggle != null

    Card(
        modifier = Modifier
            .size(itemSize)
            .clickable(
                enabled = !selectionEnabled,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                if (isSelected) 2.dp else 0.dp,
                MaterialTheme.colorScheme.primary,
                RoundedShape(8.dp)
            )
            .background(
                Color(MaterialTheme.colorScheme.primaryContainer.value, alpha = 0.15f),
                RoundedShape(8.dp)
            ),
        shape = RoundedShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemSize * 2f / 3f)
                    .clip(RoundedShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials(imageItem.name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .align(Alignment.TopEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = imageItem.name,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = androidx.compose.foundation.layout.Overflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatFileSize(imageItem.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectionEnabled) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clickable(onClick = onToggle)
                        .border(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            RoundedShape(16.dp)
                        )
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            RoundedShape(16.dp)
                        )
                        .align(Alignment.TopEnd)
                ) {
                    if (isSelected) {
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

private fun calculateColumnCount(screenWidthDp: Int): Int {
    return when {
        screenWidthDp >= 840 -> 4
        screenWidthDp >= 600 -> 3
        else -> 2
    }
}

private fun initials(name: String): String {
    return if (name.isNotBlank()) name.first().uppercase().toString() else "?"
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        bytes < 1024L * 1024L * 1024L -> "${bytes / 1024L / 1024L} MB"
        else -> "${bytes / 1024L / 1024L / 1024L} GB"
    }
}

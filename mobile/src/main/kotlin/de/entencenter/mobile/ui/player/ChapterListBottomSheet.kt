package de.entencenter.mobile.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.filled.Bookmark as BookmarkIcon
import androidx.compose.material3.filled.Flag as FlagIcon
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.Bookmark
import de.entencenter.core.data.model.Chapter

private sealed interface ChapterListItem {
    val id: String
    val timeMs: Long
}

private data class ChapterItem(
    override val id: String,
    override val timeMs: Long,
    val title: String
) : ChapterListItem

private data class BookmarkItem(
    override val id: String,
    override val timeMs: Long,
    val note: String?
) : ChapterListItem

@Composable
fun ChapterListBottomSheet(
    chapters: List<Chapter> = emptyList(),
    bookmarks: List<Bookmark> = emptyList(),
    currentPositionMs: Long = 0,
    onJumpTo: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Expanded
    )

    val items = remember(chapters, bookmarks) {
        (chapters.map { chapter ->
            ChapterItem(
                id = chapter.id,
                timeMs = chapter.startTimeMs,
                title = chapter.title
            )
        } + bookmarks.map { bookmark ->
            BookmarkItem(
                id = bookmark.id,
                timeMs = bookmark.positionMs,
                note = bookmark.note
            )
        }).sortedBy { it.timeMs }
    }

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
        sheetContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Kapitel & Lesezeichen",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (items.isEmpty()) {
                    Text(
                        text = "Keine Kapitel oder Lesezeichen verfügbar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(
                            items = items,
                            key = { it.id }
                        ) { item ->
                            val isCurrent = items
                                .lastOrNull { it.timeMs <= currentPositionMs } == item

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onJumpTo(item.timeMs) }
                                    .padding(vertical = 6.dp)
                                    .background(
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        shape = MaterialTheme.shapes.medium
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatTime(item.timeMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(48.dp)
                                )

                                Icon(
                                    imageVector = if (item is ChapterItem) {
                                        BookmarkIcon
                                    } else {
                                        FlagIcon
                                    },
                                    contentDescription = if (item is ChapterItem) {
                                        "Kapitel"
                                    } else {
                                        "Lesezeichen"
                                    },
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )

                                Text(
                                    text = when (item) {
                                        is ChapterItem -> item.title
                                        is BookmarkItem -> item.note ?: "Lesezeichen"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Divider()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(text = "Schließen")
                }
            }
        }
    )
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
}

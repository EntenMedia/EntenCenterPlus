package de.entencenter.tv.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.focusable
import androidx.compose.foundation.focus.focusObserver
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import androidx.tv.material3.TvMaterialTheme

data class Chapter(
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long? = null
)

data class Bookmark(
    val timestampMs: Long,
    val note: String = ""
)

@Composable
fun ChapterListOverlay(
    chapters: List<Chapter>,
    bookmarks: List<Bookmark>,
    currentPositionMs: Long,
    onChapterSelected: (Chapter) -> Unit,
    onBookmarkSelected: (Bookmark) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x80000000))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .width(720.dp)
                .height(520.dp),
            color = TvMaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup()
            ) {
                Text(
                    text = "Kapitel & Lesezeichen",
                    style = TvMaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 20.dp)
                )

                if (chapters.isNotEmpty()) {
                    Text(
                        text = "Kapitel",
                        style = TvMaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    chapters.forEach { chapter ->
                        ChapterRow(
                            chapter = chapter,
                            isCurrent = isCurrentPosition(chapter, currentPositionMs),
                            onClick = { onChapterSelected(chapter) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        )
                    }
                }

                if (bookmarks.isNotEmpty()) {
                    Text(
                        text = "Szenen-Lesezeichen",
                        style = TvMaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                    )
                    bookmarks.forEach { bookmark ->
                        BookmarkRow(
                            bookmark = bookmark,
                            onClick = { onBookmarkSelected(bookmark) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        )
                    }
                }

                if (chapters.isEmpty() && bookmarks.isEmpty()) {
                    Text(
                        text = "Keine Kapitel oder Lesezeichen vorhanden.",
                        style = TvMaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onClose,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(text = "Schließen")
                }
            }
        }
    }
}

private fun isCurrentPosition(chapter: Chapter, currentPositionMs: Long): Boolean {
    return currentPositionMs >= chapter.startTimeMs &&
        (chapter.endTimeMs == null || currentPositionMs < chapter.endTimeMs)
}

@Composable
private fun ChapterRow(
    chapter: Chapter,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    Row(
        modifier = modifier
            .focusable(focusRequester)
            .focusObserver { focused -> isFocused = focused }
            .background(
                if (isFocused) TvMaterialTheme.colorScheme.primaryContainer
                else Color.Transparent
            )
            .border(
                if (isFocused) 2.dp else 0.dp,
                TvMaterialTheme.colorScheme.primary
            )
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatTime(chapter.startTimeMs),
            style = TvMaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(64.dp)
        )
        Text(
            text = chapter.title,
            style = TvMaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        if (isCurrent) {
            Text(
                text = "Jetzt",
                style = TvMaterialTheme.typography.bodySmall.copy(
                    color = TvMaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun BookmarkRow(
    bookmark: Bookmark,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    Row(
        modifier = modifier
            .focusable(focusRequester)
            .focusObserver { focused -> isFocused = focused }
            .background(
                if (isFocused) TvMaterialTheme.colorScheme.primaryContainer
                else Color.Transparent
            )
            .border(
                if (isFocused) 2.dp else 0.dp,
                TvMaterialTheme.colorScheme.primary
            )
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatTime(bookmark.timestampMs),
            style = TvMaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(64.dp)
        )
        Text(
            text = bookmark.takeIf { it.note.isNotBlank() }?.note ?: "Lesezeichen",
            style = TvMaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}

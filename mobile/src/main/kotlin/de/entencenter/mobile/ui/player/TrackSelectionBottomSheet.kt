package de.entencenter.mobile.ui.player

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.AudioTrackInfo
import de.entencenter.core.data.model.SubtitleTrackInfo

@Composable
fun TrackSelectionBottomSheet(
    audioTracks: List<AudioTrackInfo>,
    subtitleTracks: List<SubtitleTrackInfo>,
    selectedAudioTrackId: String?,
    selectedSubtitleTrackId: String?,
    onAudioTrackSelected: (AudioTrackInfo) -> Unit,
    onSubtitleTrackSelected: (SubtitleTrackInfo?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = remember { rememberModalBottomSheetState(initialValue = ModalBottomSheetValue.Expanded) }

    LaunchedEffect(sheetState) {
        sheetState.expand()
    }

    ModalBottomSheet(
        modifier = modifier,
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        sheetContent = {
            TrackSelectionContent(
                audioTracks = audioTracks,
                subtitleTracks = subtitleTracks,
                selectedAudioTrackId = selectedAudioTrackId,
                selectedSubtitleTrackId = selectedSubtitleTrackId,
                onAudioTrackSelected = onAudioTrackSelected,
                onSubtitleTrackSelected = onSubtitleTrackSelected,
                onDismiss = onDismiss
            )
        }
    )
}

@Composable
private fun TrackSelectionContent(
    audioTracks: List<AudioTrackInfo>,
    subtitleTracks: List<SubtitleTrackInfo>,
    selectedAudioTrackId: String?,
    selectedSubtitleTrackId: String?,
    onAudioTrackSelected: (AudioTrackInfo) -> Unit,
    onSubtitleTrackSelected: (SubtitleTrackInfo?) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .defaultMinSize(minHeight = 56.dp)
    ) {
        Text(
            text = "Tonspur & Untertitel",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Text(
            text = "Tonspur",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(items = audioTracks, key = { it.id }) { track ->
                AudioTrackRow(
                    track = track,
                    isSelected = selectedAudioTrackId == track.id,
                    onClick = { onAudioTrackSelected(track) }
                )
            }
        }

        Text(
            text = "Untertitel",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        SubtitleTrackRow(
            track = null,
            isSelected = selectedSubtitleTrackId == null,
            onClick = { onSubtitleTrackSelected(null) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth()
        ) {
            items(items = subtitleTracks, key = { it.id }) { track ->
                SubtitleTrackRow(
                    track = track,
                    isSelected = selectedSubtitleTrackId == track.id,
                    onClick = { onSubtitleTrackSelected(track) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun AudioTrackRow(
    track: AudioTrackInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    ListItem(
        modifier = Modifier.fillMaxWidth(),
        leading = {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    unselectedColor = colorScheme.onSurfaceVariant,
                    selectedColor = colorScheme.primary
                )
            )
        },
        title = {
            Text(
                text = track.language.ifEmpty { "Unbekannt" },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        subtitle = {
            val bitrate = track.bitrateKbps?.let { "$it kbit/s" } ?: "Unbekannt"
            Text(
                text = "${track.codec} • $bitrate${if (track.isDefault) " (Standard)" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        },
        onClick = onClick
    )
}

@Composable
private fun SubtitleTrackRow(
    track: SubtitleTrackInfo?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val title = if (track == null) "Aus" else track.language.ifEmpty { "Unbekannt" }
    val subtitle = if (track == null) null else {
        val source = if (track.isOnline) "Online" else "Lokal"
        "${track.format} • $source${if (track.isDefault) " (Standard)" else ""}"
    }

    ListItem(
        modifier = Modifier.fillMaxWidth(),
        leading = {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    unselectedColor = colorScheme.onSurfaceVariant,
                    selectedColor = colorScheme.primary
                )
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        subtitle = {
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        },
        onClick = onClick
    )
}

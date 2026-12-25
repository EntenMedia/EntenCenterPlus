package de.entencenter.tv.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.AudioTrackInfo
import de.entencenter.core.data.model.SubtitleTrackInfo

@Composable
fun TrackSelectionDialog(
    audioTracks: List<AudioTrackInfo>,
    subtitleTracks: List<SubtitleTrackInfo>,
    selectedAudioIndex: Int?,
    selectedSubtitleIndex: Int?,
    onAudioSelected: (Int) -> Unit,
    onSubtitleSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Tonspur / Untertitel")
        },
        text = {
            TrackSelectionList(
                audioTracks = audioTracks,
                subtitleTracks = subtitleTracks,
                selectedAudioIndex = selectedAudioIndex,
                selectedSubtitleIndex = selectedSubtitleIndex,
                onAudioSelected = onAudioSelected,
                onSubtitleSelected = onSubtitleSelected
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Fertig")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Abbrechen")
            }
        }
    )
}

@Composable
private fun TrackSelectionList(
    audioTracks: List<AudioTrackInfo>,
    subtitleTracks: List<SubtitleTrackInfo>,
    selectedAudioIndex: Int?,
    selectedSubtitleIndex: Int?,
    onAudioSelected: (Int) -> Unit,
    onSubtitleSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        if (audioTracks.isNotEmpty()) {
            Text(
                text = "Tonspuren",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(items = audioTracks) { index, track ->
                    AudioTrackItem(
                        track = track,
                        index = index,
                        isSelected = selectedAudioIndex == index,
                        onClick = { onAudioSelected(index) }
                    )
                }
            }
        }

        if (subtitleTracks.isNotEmpty()) {
            Text(
                text = "Untertitel",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(items = subtitleTracks) { index, track ->
                    SubtitleTrackItem(
                        track = track,
                        index = index,
                        isSelected = selectedSubtitleIndex == index,
                        onClick = { onSubtitleSelected(index) }
                    )
                }
            }
        }

        if (audioTracks.isEmpty() && subtitleTracks.isEmpty()) {
            Text(text = "Keine Spuren verfügbar")
        }
    }
}

@Composable
private fun AudioTrackItem(
    track: AudioTrackInfo,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors()
        )
        Text(
            text = formatAudioTrack(track),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun SubtitleTrackItem(
    track: SubtitleTrackInfo,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors()
        )
        Text(
            text = formatSubtitleTrack(track),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun formatAudioTrack(track: AudioTrackInfo): String {
    return buildString {
        append(track.language ?: "Unbekannt")
        if (track.codec.isNotBlank()) {
            append(" (${track.codec})")
        }
        if (track.isDefault) {
            append(" • Standard")
        }
    }
}

private fun formatSubtitleTrack(track: SubtitleTrackInfo): String {
    return buildString {
        append(track.language ?: "Unbekannt")
        if (track.format.isNotBlank()) {
            append(" (${track.format})")
        }
        if (track.isDefault) {
            append(" • Standard")
        }
        if (track.isOnline) {
            append(" • Online")
        }
    }
}

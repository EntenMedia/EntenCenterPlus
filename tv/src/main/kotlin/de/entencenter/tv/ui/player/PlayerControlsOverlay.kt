package de.entencenter.tv.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.focus.FocusRequester
import androidx.compose.foundation.focus.focusOrder
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun PlayerControlsOverlay(
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    val focusRequester = remember { FocusRequester() }
    val speedOptions = listOf(0.5f, 1.0f, 1.5f, 2.0f)
    val speedIndex = speedOptions.indexOf(state.playbackSpeed).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xCC000000))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .focusOrder(1)
        ) {
            Text(
                text = "Wiedergabe",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.focusOrder(2)
            ) {
                Icon(
                    imageVector = androidx.compose.material3.Icons.Default.Close,
                    contentDescription = "Schließen",
                    tint = Color.White
                )
            }
        }

        Divider(color = Color(0x33FFFFFF))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { viewModel.playPause() },
                modifier = Modifier.weight(1f).focusOrder(3)
            ) {
                Icon(
                    imageVector = if (state.isPlaying) androidx.compose.material3.Icons.Default.Pause else androidx.compose.material3.Icons.Default.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Wiedergabe",
                    tint = Color.White
                )
            }

            Button(
                onClick = {
                    val nextIndex = (speedIndex + 1) % speedOptions.size
                    viewModel.setPlaybackSpeed(speedOptions[nextIndex])
                },
                modifier = Modifier.weight(1f).focusOrder(4)
            ) {
                Text(
                    text = "${speedOptions[speedIndex]}x",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }

            Button(
                onClick = { viewModel.selectNextAudioTrack() },
                modifier = Modifier.weight(1f).focusOrder(5)
            ) {
                val track = state.currentAudioTrack
                Text(
                    text = track?.name ?: track?.language ?: "Tonspur",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }

            Button(
                onClick = { viewModel.selectNextSubtitleTrack() },
                modifier = Modifier.weight(1f).focusOrder(6)
            ) {
                val track = state.currentSubtitleTrack
                Text(
                    text = if (track == null) "Untertitel aus" else (track.name ?: track.language ?: "Untertitel"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }
        }

        Divider(color = Color(0x33FFFFFF))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = formatTime(state.positionMs),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier.width(40.dp)
            )
            Slider(
                value = state.positionMs.coerceIn(0, state.durationMs).toFloat(),
                onValueChange = { viewModel.seekTo(it.toLong()) },
                valueRange = 0f..state.durationMs.coerceAtLeast(1).toFloat(),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
            Text(
                text = formatTime(state.durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier.width(40.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Audio: ${state.currentAudioTrack?.name ?: state.currentAudioTrack?.language ?: "–"}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xB3FFFFFF)
            )
            Text(
                text = "Untertitel: ${state.currentSubtitleTrack?.name ?: state.currentSubtitleTrack?.language ?: "aus"}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xB3FFFFFF)
            )
        }
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "${minutes % 60}:${seconds.toString().padStart(2, '0')}"
}

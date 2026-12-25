package de.entencenter.mobile.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.AudioTrackInfo
import de.entencenter.core.data.model.SubtitleTrackInfo
import de.entencenter.mobile.ui.player.component.PlaybackSpeedMenu
import de.entencenter.mobile.ui.player.component.TouchSeekBar
import kotlinx.coroutines.flow.collectAsState

@Composable
fun PlayerControlsOverlay(
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    var controlsVisible by remember { mutableStateOf(true) }
    var showAudioMenu by remember { mutableStateOf(false) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable { controlsVisible = !controlsVisible },
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = uiState.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { viewModel.onClosePlayer() }) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Schließen",
                    tint = Color.White
                )
            }
        }

        // Center controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Seek bar
            TouchSeekBar(
                position = uiState.positionMs,
                duration = uiState.durationMs,
                onSeek = { viewModel.onSeek(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Main playback controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerControlButton(
                    icon = Icons.Default.Replay30Seconds,
                    onClick = { viewModel.onSeekBackward() },
                    contentDescription = "30 Sekunden zurück"
                )

                PlayerControlButton(
                    icon = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    onClick = { viewModel.onPlayPause() },
                    contentDescription = if (uiState.isPlaying) "Pause" else "Wiedergeben"
                )

                PlayerControlButton(
                    icon = Icons.Default.Forward30Seconds,
                    onClick = { viewModel.onSeekForward() },
                    contentDescription = "30 Sekunden vor"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerControlButton(
                    icon = Icons.Default.TrackChanges,
                    onClick = { showAudioMenu = true },
                    contentDescription = "Tonspur auswählen"
                )

                PlayerControlButton(
                    icon = Icons.Default.ClosedCaption,
                    onClick = { showSubtitleMenu = true },
                    contentDescription = "Untertitel auswählen"
                )

                PlayerControlButton(
                    icon = Icons.Default.Speed,
                    onClick = { showSpeedMenu = true },
                    contentDescription = "Wiedergabegeschwindigkeit"
                )

                PlayerControlButton(
                    icon = Icons.Default.Timer,
                    onClick = { viewModel.onToggleSleepTimer() },
                    contentDescription = "Einschlaf-Timer"
                )

                PlayerControlButton(
                    icon = Icons.Default.CameraAlt,
                    onClick = { viewModel.onCaptureScreenshot() },
                    contentDescription = "Screenshot"
                )
            }
        }

        // Audio track menu
        AnimatedVisibility(
            visible = showAudioMenu,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            SingleChoiceMenu(
                title = "Tonspur",
                items = uiState.audioTracks,
                selected = uiState.currentAudioTrack,
                itemLabel = { it.language ?: it.codec ?: "Unbekannt" },
                onItemClick = { track ->
                    viewModel.onAudioTrackSelected(track)
                    showAudioMenu = false
                },
                onDismiss = { showAudioMenu = false }
            )
        }

        // Subtitle track menu
        AnimatedVisibility(
            visible = showSubtitleMenu,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            SingleChoiceMenu(
                title = "Untertitel",
                items = uiState.subtitleTracks,
                selected = uiState.currentSubtitleTrack,
                itemLabel = { it.language ?: it.format ?: "Unbekannt" },
                onItemClick = { track ->
                    viewModel.onSubtitleTrackSelected(track)
                    showSubtitleMenu = false
                },
                onDismiss = { showSubtitleMenu = false }
            )
        }

        // Playback speed menu
        AnimatedVisibility(
            visible = showSpeedMenu,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            PlaybackSpeedMenu(
                currentSpeed = uiState.playbackSpeed,
                onSpeedSelected = { speed ->
                    viewModel.onPlaybackSpeedSelected(speed)
                    showSpeedMenu = false
                },
                onDismiss = { showSpeedMenu = false }
            )
        }
    }
}

@Composable
private fun PlayerControlButton(
    icon: ImageVector,
    onClick: () -> Unit,
    contentDescription: String
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White
        )
    }
}

@Composable
private fun <T : Any> SingleChoiceMenu(
    title: String,
    items: List<T>,
    selected: T?,
    itemLabel: (T) -> String,
    onItemClick: (T) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(8.dp)
        ) {
            items(items) { item ->
                val isSelected = selected == item
                ListItem(
                    onClick = { onItemClick(item) },
                    headlineContent = {
                        Text(
                            text = itemLabel(item),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Unspecified
                        )
                    },
                    trailingContent = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        }
        TextButton(onClick = onDismiss) {
            Text(text = "Schließen")
        }
    }
}

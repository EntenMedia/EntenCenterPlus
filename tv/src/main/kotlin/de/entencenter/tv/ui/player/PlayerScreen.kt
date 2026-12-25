package de.entencenter.tv.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView

@Composable
fun PlayerScreen(
    player: Player,
    onBack: () -> Unit,
    onPictureInPicture: () -> Unit = {},
    onNextEpisode: () -> Unit = {},
    onSkipIntro: () -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onSleepTimerChanged: (Int) -> Unit = {},
    onEqualizerChanged: (FloatArray) -> Unit = {},
    onReplayGainChanged: (Boolean) -> Unit = {},
    onCrossfadeChanged: (Boolean) -> Unit = {},
    onNightModeChanged: (Boolean) -> Unit = {},
    onLyricsToggled: (Boolean) -> Unit = {},
    onSpeedChanged: (Float) -> Unit = {},
    onAudioTrackSelected: (Int) -> Unit = {},
    onSubtitleSelected: (Int) -> Unit = {},
    onChapterSelected: (Int) -> Unit = {},
    onRotate: () -> Unit = {},
) {
    var showControls by remember { mutableStateOf(true) }
    var isNightMode by remember { mutableStateOf(false) }
    var isLyricsVisible by remember { mutableStateOf(false) }
    var sleepTimerMinutes by remember { mutableStateOf(0) }
    var equalizerBands by remember { mutableStateOf(FloatArray(7) { 0f }) }
    var playbackSpeed by remember { mutableStateOf(1f) }

    val position = player.currentPosition
    val duration = if (player.duration == C.TIME_UNSET) 0L else player.duration

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusable()
    ) {
        PlayerView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            player = player
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.BottomCenter)
        ) {
            if (showControls) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xDD000000),
                                    Color(0x00000000)
                                )
                            )
                        )
                ) {
                    Slider(
                        value = position.coerceIn(0, duration.coerceAtLeast(1)).toFloat(),
                        onValueChange = { player.seekTo(it.toLong()) },
                        valueRange = 0f..duration.coerceAtLeast(1).toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "${formatTime(position)} / ${formatTime(duration)}",
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        TvIconButton(
                            onClick = { player.seekTo(player.currentPosition - 10_000) },
                            icon = Icons.Default.Replay,
                            label = "Zurück 10s"
                        )

                        TvIconButton(
                            onClick = { player.playWhenReady = !player.playWhenReady },
                            icon = if (player.playWhenReady) Icons.Default.Pause else Icons.Default.PlayArrow,
                            label = if (player.playWhenReady) "Pause" else "Abspielen"
                        )

                        TvIconButton(
                            onClick = { player.seekTo(player.currentPosition + 10_000) },
                            icon = Icons.Default.Forward,
                            label = "Vor 10s"
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        TvIconButton(
                            onClick = { onSkipIntro() },
                            icon = Icons.Default.SkipNext,
                            label = "Intro überspringen"
                        )

                        TvIconButton(
                            onClick = { onNextEpisode() },
                            icon = Icons.Default.PlayListAdd,
                            label = "Nächste Folge"
                        )

                        TvIconButton(
                            onClick = { onPictureInPicture() },
                            icon = Icons.Default.PictureInPicture,
                            label = "Bild-in-Bild"
                        )

                        TvIconButton(
                            onClick = { onTakeScreenshot() },
                            icon = Icons.Default.CameraAlt,
                            label = "Screenshot"
                        )

                        TvIconButton(
                            onClick = { onBack() },
                            icon = Icons.Default.ArrowBack,
                            label = "Zurück"
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        TvIconButton(
                            onClick = { onSpeedChanged(playbackSpeed) },
                            icon = Icons.Default.Speed,
                            label = "Geschwindigkeit"
                        )

                        TvIconButton(
                            onClick = { onAudioTrackSelected(0) },
                            icon = Icons.Default.AudioTrack,
                            label = "Tonspur"
                        )

                        TvIconButton(
                            onClick = { onSubtitleSelected(0) },
                            icon = Icons.Default.ClosedCaption,
                            label = "Untertitel"
                        )

                        TvIconButton(
                            onClick = { onRotate() },
                            icon = Icons.Default.RotateLeft,
                            label = "Drehen"
                        )

                        TvIconButton(
                            onClick = { onNightModeChanged(!isNightMode) },
                            icon = if (isNightMode) Icons.Default.Brightness7 else Icons.Default.Brightness3,
                            label = if (isNightMode) "Tagmodus" else "Nachtmodus"
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        TvTextButton(
                            onClick = { onSleepTimerChanged((sleepTimerMinutes + 15) % 135) },
                            label = "Schlaftimer: $sleepTimerMinutes Min"
                        )

                        TvTextButton(
                            onClick = { onEqualizerChanged(equalizerBands) },
                            label = "Equalizer"
                        )

                        TvTextButton(
                            onClick = { onLyricsToggled(!isLyricsVisible) },
                            label = if (isLyricsVisible) "Songtexte ausblenden" else "Songtexte anzeigen"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvIconButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Column(
        modifier = Modifier
            .size(80.dp)
            .clickable(
                onClick = onClick,
                role = Role.Button
            )
            .focusable()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)
        )
    }
}

@Composable
private fun TvTextButton(
    onClick: () -> Unit,
    label: String
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.focusable()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

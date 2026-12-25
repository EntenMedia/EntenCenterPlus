package de.entencenter.tv.ui.preview.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.focus.focusRequester
import androidx.compose.foundation.focus.FocusRequester
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import de.entencenter.core.data.model.SlideshowSettings

@Composable
fun SlideshowControls(
    isPlaying: Boolean,
    currentIndex: Int,
    totalCount: Int,
    settings: SlideshowSettings,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSettingsChanged: (SlideshowSettings) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSettings by remember { mutableStateOf(false) }

    val playPauseRequester = remember { FocusRequester() }
    val settingsRequester = remember { FocusRequester() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(
                    id = R.string.preview_slideshow_image_of,
                    currentIndex.coerceAtLeast(1),
                    totalCount.coerceAtLeast(1)
                ),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.focusRequester(playPauseRequester)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(
                            id = if (isPlaying) R.string.preview_slideshow_pause else R.string.preview_slideshow_play
                        )
                    }
                    Text(
                        text = stringResource(
                            id = if (isPlaying) R.string.preview_slideshow_pause else R.string.preview_slideshow_play
                        )
                    )
                }

                Button(
                    onClick = onPrevious
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(id = R.string.preview_slideshow_previous)
                    )
                    Text(text = stringResource(id = R.string.preview_slideshow_previous))
                }

                Button(
                    onClick = onNext
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = stringResource(id = R.string.preview_slideshow_next)
                    )
                    Text(text = stringResource(id = R.string.preview_slideshow_next))
                }

                Button(
                    onClick = { showSettings = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(id = R.string.preview_slideshow_settings)
                    )
                    Text(text = stringResource(id = R.string.preview_slideshow_settings))
                }

                Button(
                    onClick = onExit
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(id = R.string.preview_slideshow_exit)
                    )
                    Text(text = stringResource(id = R.string.preview_slideshow_exit))
                }
            }

            if (showSettings) {
                SlideshowSettingsCard(
                    settings = settings,
                    onSettingsChanged = onSettingsChanged,
                    onClose = { showSettings = false },
                    modifier = Modifier.focusRequester(settingsRequester)
                )
            }
        }
    }
}

@Composable
private fun SlideshowSettingsCard(
    settings: SlideshowSettings,
    onSettingsChanged: (SlideshowSettings) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var interval by remember(settings.intervalSeconds) { mutableIntStateOf(settings.intervalSeconds) }
    var repeat by remember(settings.repeat) { mutableStateOf(settings.repeat) }
    var shuffle by remember(settings.shuffle) { mutableStateOf(settings.shuffle) }

    Card(
        modifier = modifier
            .padding(16.dp)
            .width(420.dp),
        elevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.preview_slideshow_settings),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.size(16.dp))

            Slider(
                value = interval.toFloat(),
                onValueChange = { interval = it.toInt() },
                valueRange = 1f..60f,
                steps = 59
            )
            Text(
                text = "${stringResource(id = R.string.preview_slideshow_interval)}: $interval s",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.size(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = repeat,
                    onCheckedChange = { repeat = it }
                )
                Text(
                    text = stringResource(id = R.string.preview_slideshow_repeat),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.size(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = shuffle,
                    onCheckedChange = { shuffle = it }
                )
                Text(
                    text = stringResource(id = R.string.preview_slideshow_shuffle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.size(20.dp))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onClose
                ) {
                    Text(text = stringResource(id = R.string.preview_slideshow_close))
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        onSettingsChanged(
                            settings.copy(
                                intervalSeconds = interval,
                                repeat = repeat,
                                shuffle = shuffle
                            )
                        )
                        onClose()
                    }
                ) {
                    Text(text = stringResource(id = R.string.preview_slideshow_apply))
                }
            }
        }
    }
}

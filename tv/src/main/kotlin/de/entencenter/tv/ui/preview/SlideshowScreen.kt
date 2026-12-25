package de.entencenter.tv.ui.preview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusProperties
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberImagePainter
import de.entencenter.tv.ui.preview.component.SlideshowControls
import de.entencenter.tv.ui.preview.component.ZoomableImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SlideshowScreen(
    onExitRequested: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val viewModel: SlideshowViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    var controlsVisible by mutableStateOf(true)

    val intervalMillis = uiState.settings?.intervalSeconds?.let { it * 1000L } ?: 5000L

    LaunchedEffect(uiState.isPlaying, intervalMillis) {
        if (!uiState.isPlaying) return@LaunchedEffect
        while (true) {
            delay(intervalMillis.coerceAtLeast(1000))
            viewModel.next()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusable()
            .focusProperties { it.copy(alwaysRequestFocus = true) }
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyUp) {
                    when (keyEvent.key) {
                        Key.DPAD_LEFT, Key.ARROW_LEFT -> {
                            viewModel.previous()
                            controlsVisible = true
                            true
                        }
                        Key.DPAD_RIGHT, Key.ARROW_RIGHT -> {
                            viewModel.next()
                            controlsVisible = true
                            true
                        }
                        Key.DPAD_UP, Key.ARROW_UP -> {
                            controlsVisible = true
                            focusManager.moveFocus(FocusDirection.Up)
                            true
                        }
                        Key.DPAD_DOWN, Key.ARROW_DOWN -> {
                            controlsVisible = true
                            focusManager.moveFocus(FocusDirection.Down)
                            true
                        }
                        Key.ENTER, Key.DPAD_CENTER -> {
                            if (uiState.isPlaying) {
                                viewModel.pause()
                            } else {
                                viewModel.resume()
                            }
                            controlsVisible = true
                            true
                        }
                        Key.ESCAPE, Key.BACK -> {
                            viewModel.stop()
                            onExitRequested()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        val currentImage = uiState.currentImage
        val painter = if (currentImage != null) {
            rememberImagePainter(
                request = currentImage.url,
                fallback = ColorPainter(Color.DarkGray)
            )
        } else {
            ColorPainter(Color.Black)
        }

        ZoomableImage(
            painter = painter,
            modifier = Modifier.fillMaxSize().clipToBounds(),
            contentDescription = currentImage?.name
        )

        if (uiState.images.isEmpty()) {
            Text(
                text = "Keine Bilder verfügbar",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Text(
                    text = uiState.currentImage?.name ?: "",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 32.dp)
                )

                Text(
                    text = "${uiState.currentIndex + 1} / ${uiState.images.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 32.dp)
                )

                Spacer(modifier = Modifier.weight(1f))

                SlideshowControls(
                    isPlaying = uiState.isPlaying,
                    currentIndex = uiState.currentIndex,
                    totalCount = uiState.images.size,
                    settings = uiState.settings,
                    onNext = {
                        viewModel.next()
                        controlsVisible = true
                    },
                    onPrevious = {
                        viewModel.previous()
                        controlsVisible = true
                    },
                    onSettingsChanged = { newSettings ->
                        viewModel.updateSettings(newSettings)
                        controlsVisible = true
                    },
                    onExit = {
                        viewModel.stop()
                        onExitRequested()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                )
            }
        }
    }
}

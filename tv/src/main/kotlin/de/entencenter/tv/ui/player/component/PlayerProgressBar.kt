package de.entencenter.tv.ui.player.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateTo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focus.focusObserver
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.Util
import kotlinx.coroutines.launch

data class Chapter(val startTimeMs: Long, val title: String)

@Composable
fun PlayerProgressBar(
    player: Player,
    chapters: List<Chapter> = emptyList(),
    modifier: Modifier = Modifier,
    onPositionChanged: ((Long) -> Unit)? = null,
    seekJumpMs: Long = 10_000
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    var isFocused by remember { mutableStateOf(false) }
    val playheadAnim = remember { Animatable(0f) }

    val duration = player.duration
    val currentPosition = player.currentPosition
    val bufferedProgress = player.bufferedPercentage / 100f

    LaunchedEffect(currentPosition, duration) {
        if (duration > 0) {
            coroutineScope.launch {
                playheadAnim.animateTo(currentPosition.toFloat() / duration)
            }
        }
    }

    val progress = if (duration > 0) playheadAnim.value else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .focusable(focusRequester = focusRequester)
            .focusObserver { focusedState ->
                isFocused = focusedState.isFocused
            }
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.DpadLeft -> {
                            val newPos = (currentPosition - seekJumpMs).coerceAtLeast(0)
                            player.seekTo(newPos)
                            onPositionChanged?.invoke(newPos)
                            true
                        }
                        Key.DpadRight -> {
                            val maxDuration = duration.coerceAtLeast(0)
                            val newPos = (currentPosition + seekJumpMs).coerceAtMost(maxDuration)
                            player.seekTo(newPos)
                            onPositionChanged?.invoke(newPos)
                            true
                        }
                        Key.DpadEnter, Key.Enter -> {
                            focusManager.clearFocus()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .clipToBounds()
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .align(Alignment.TopCenter)
                .padding(top = 16.dp, horizontal = 24.dp)
        ) {
            Canvas(modifier = matchParentSize()) {
                val width = size.width
                val height = size.height
                val trackY = height / 2f
                val trackHeight = 4f.dp.toPx()
                val trackRadius = trackHeight / 2f

                val playedColor = if (isFocused) Color(0xFFBB86FC) else Color(0xFF03DAC6)
                val chapterColor = if (isFocused) Color(0xFFFFFFFF) else Color(0xFF9E9E9E)
                val playheadColor = if (isFocused) Color(0xFFFFFFFF) else playedColor

                // Background track
                drawRoundRect(
                    color = Color(0xFF3A3A3A),
                    topLeft = Offset(0f, trackY - trackRadius),
                    size = Size(width, trackHeight),
                    cornerRadius = trackRadius
                )

                // Buffered track
                val bufferedWidth = width * bufferedProgress.coerceIn(0f, 1f)
                if (bufferedWidth > 0) {
                    drawRoundRect(
                        color = Color(0xFF5A5A5A),
                        topLeft = Offset(0f, trackY - trackRadius),
                        size = Size(bufferedWidth, trackHeight),
                        cornerRadius = trackRadius
                    )
                }

                // Played track
                val playedWidth = width * progress.coerceIn(0f, 1f)
                if (playedWidth > 0) {
                    drawRoundRect(
                        color = playedColor,
                        topLeft = Offset(0f, trackY - trackRadius),
                        size = Size(playedWidth, trackHeight),
                        cornerRadius = trackRadius
                    )
                }

                // Chapter markers
                if (duration > 0) {
                    chapters.forEach { chapter ->
                        val x = (chapter.startTimeMs.toFloat() / duration) * width
                        drawLine(
                            color = chapterColor,
                            start = Offset(x, trackY - trackHeight * 2f),
                            end = Offset(x, trackY + trackHeight * 2f),
                            strokeWidth = 2f.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Playhead
                val playheadX = width * progress.coerceIn(0f, 1f)
                val playheadRadius = if (isFocused) 10f.dp.toPx() else 6f.dp.toPx()
                drawCircle(
                    color = playheadColor,
                    center = Offset(playheadX, trackY),
                    radius = playheadRadius
                )

                // Focus glow
                if (isFocused) {
                    drawCircle(
                        color = Color(0x77BB86FC),
                        center = Offset(playheadX, trackY),
                        radius = playheadRadius + 4f.dp.toPx()
                    )
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, top = 8.dp)
        ) {
            Text(
                text = Util.formatTime(currentPosition),
                color = if (isFocused) Color.White else Color(0xFFE0E0E0),
                fontSize = 14.sp,
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (duration > 0) Util.formatTime(duration) else "--:--",
                color = if (isFocused) Color.White else Color(0xFFE0E0E0),
                fontSize = 14.sp,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

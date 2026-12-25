package de.entencenter.mobile.ui.player.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.onSizeChanged
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CornerRadius
import androidx.compose.ui.graphics.drawCircle
import androidx.compose.ui.graphics.drawRoundRect
import androidx.compose.ui.input.pointer.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toPx

@Composable
fun TouchSeekBar(
    progress: Float,
    bufferedProgress: Float,
    onSeek: (Float) -> Unit,
    onSeekStart: () -> Unit = {},
    onSeekEnd: () -> Unit = {},
    thumbColor: Color = Color(0xFF03DAC6),
    progressColor: Color = Color(0xFF03DAC6),
    bufferedColor: Color = Color(0xFF37474F),
    trackColor: Color = Color(0xFF757575),
    thumbSize: Dp = 16.dp,
    trackHeight: Dp = 4.dp,
    enabled: Boolean = true,
    showLabels: Boolean = true,
    currentTimeMs: Long = 0,
    durationMs: Long = 0,
    timeColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val trackHeightPx = trackHeight.toPx(density)
    val thumbSizePx = thumbSize.toPx(density)
    val thumbRadius = thumbSizePx / 2f

    var layoutWidth by remember { mutableFloatStateOf(0f) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    val progressState = rememberUpdatedState(progress)
    val bufferedProgressState = rememberUpdatedState(bufferedProgress)
    val onSeekState = rememberUpdatedState(onSeek)
    val onSeekStartState = rememberUpdatedState(onSeekStart)
    val onSeekEndState = rememberUpdatedState(onSeekEnd)

    val currentProgress = if (isDragging) dragProgress else progressState.value
    val currentBuffered = bufferedProgressState.value

    val disabledAlpha = if (enabled) 1f else 0.5f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .align(Alignment.CenterVertically)
                .onSizeChanged {
                    canvasSize = it.size
                    layoutWidth = it.size.width.toFloat()
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { change, offset ->
                            if (!enabled) return@detectDragGestures
                            isDragging = true
                            onSeekStartState.value()
                            val width = canvasSize.width
                            dragProgress = if (width > thumbSizePx) {
                                ((change.position.x - thumbRadius) / (width - thumbSizePx)).coerceIn(0f, 1f)
                            } else 0f
                            onSeekState.value(dragProgress)
                        },
                        onDrag = { change, offset ->
                            if (!enabled || !isDragging) return@detectDragGestures
                            val width = canvasSize.width
                            dragProgress = if (width > thumbSizePx) {
                                ((change.position.x - thumbRadius) / (width - thumbSizePx)).coerceIn(0f, 1f)
                            } else 0f
                        },
                        onDragEnd = {
                            if (!enabled || !isDragging) return@detectDragGestures
                            isDragging = false
                            onSeekEndState.value()
                            onSeekState.value(dragProgress)
                        }
                    )
                }
        ) {
            val width = size.width
            val trackY = size.height / 2f
            val trackRectTop = trackY - trackHeightPx / 2f

            val effectiveTrackColor = trackColor.copy(alpha = trackColor.alpha * disabledAlpha)
            val effectiveBufferedColor = bufferedColor.copy(alpha = bufferedColor.alpha * disabledAlpha)
            val effectiveProgressColor = progressColor.copy(alpha = progressColor.alpha * disabledAlpha)
            val effectiveThumbColor = thumbColor.copy(alpha = thumbColor.alpha * disabledAlpha)

            // Hintergrund-Track
            drawRoundRect(
                color = effectiveTrackColor,
                topLeft = Offset(0f, trackRectTop),
                size = Size(width, trackHeightPx),
                cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
            )

            // Buffered
            if (currentBuffered > 0f) {
                val bufferedWidth = width * currentBuffered.coerceIn(0f, 1f)
                drawRoundRect(
                    color = effectiveBufferedColor,
                    topLeft = Offset(0f, trackRectTop),
                    size = Size(bufferedWidth, trackHeightPx),
                    cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                )
            }

            // Progress
            if (currentProgress > 0f) {
                val progressWidth = width * currentProgress.coerceIn(0f, 1f)
                drawRoundRect(
                    color = effectiveProgressColor,
                    topLeft = Offset(0f, trackRectTop),
                    size = Size(progressWidth, trackHeightPx),
                    cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                )
            }

            // Thumb
            val thumbX = (width - thumbSizePx) * currentProgress.coerceIn(0f, 1f) + thumbRadius
            drawCircle(
                color = effectiveThumbColor,
                center = Offset(thumbX, trackY),
                radius = thumbRadius
            )
        }

        if (showLabels) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(top = 4.dp)
            ) {
                BasicText(
                    text = "${formatTime(currentTimeMs)} / ${formatTime(durationMs)}",
                    style = TextStyle(
                        color = timeColor.copy(alpha = timeColor.alpha * disabledAlpha),
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}

package de.entencenter.mobile.ui.mediathek.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Fill
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun RatingStars(
    rating: Double? = null,
    onRatingChange: ((Double) -> Unit)? = null,
    modifier: Modifier = Modifier,
    starSize: Dp = 32.dp,
    readOnly: Boolean = false,
    showText: Boolean = false
) {
    val density = LocalDensity.current
    val starSizePx = with(density) { starSize.toPx() }
    val activeColor = Color(0xFFF59E0B)
    val inactiveColor = Color(0xFF9CA3AF)

    var currentRating by remember(rating) { mutableStateOf(rating ?: 0.0) }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { index ->
            val starNumber = (index + 1).toDouble()
            val fill = when {
                currentRating >= starNumber -> 1f
                currentRating >= starNumber - 0.5 -> 0.5f
                else -> 0f
            }

            Star(
                fill = fill,
                size = starSize,
                activeColor = activeColor,
                inactiveColor = inactiveColor,
                modifier = if (readOnly || onRatingChange == null) {
                    Modifier
                } else {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { offset ->
                                val half = starSizePx / 2f
                                val newRating = if (offset.x < half) starNumber - 0.5 else starNumber
                                val clamped = newRating.coerceIn(0.0, 5.0)
                                currentRating = clamped
                                onRatingChange(clamped)
                            }
                        )
                    }
                }
            )
        }

        if (showText && currentRating > 0) {
            Text(
                text = String.format("%.1f / 5", currentRating),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun Star(
    fill: Float,
    size: Dp,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx() }

    androidx.compose.foundation.Canvas(
        modifier = modifier.size(size),
        onDraw = {
            val starPath = buildStarPath()
            scale(scale = sizePx / 24f, pivot = Offset.Zero) {
                drawPath(
                    path = starPath,
                    color = inactiveColor,
                    style = Stroke(width = 1.5f)
                )

                if (fill > 0f) {
                    clipRect(
                        left = 0f,
                        top = 0f,
                        right = 12f * fill * 2f,
                        bottom = 24f
                    ) {
                        drawPath(
                            path = starPath,
                            color = activeColor,
                            style = Fill
                        )
                    }
                }
            }
        }
    )
}

private fun buildStarPath(): Path = Path().apply {
    moveTo(12f, 1.0f)
    lineTo(13.6f, 7.6f)
    lineTo(20.0f, 8.0f)
    lineTo(15.0f, 12.0f)
    lineTo(17.0f, 18.0f)
    lineTo(12.0f, 15.0f)
    lineTo(7.0f, 18.0f)
    lineTo(9.0f, 12.0f)
    lineTo(4.0f, 8.0f)
    lineTo(10.4f, 7.6f)
    close()
}

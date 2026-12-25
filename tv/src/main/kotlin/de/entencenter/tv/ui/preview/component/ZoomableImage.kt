package de.entencenter.tv.ui.preview.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.onKeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Offset
import androidx.compose.ui.graphics.Painter

@Composable
fun ZoomableImage(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    maxScale: Float = 4f,
    minScale: Float = 0.5f,
    stepScale: Float = 0.5f,
    panStep: Float = 16f,
    onScaleChange: ((Float) -> Unit)? = null
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusable()
            .onKeyEvent {
                if (it.type != KeyEventType.KeyUp) {
                    when (it.key) {
                        Key.DPAD_LEFT -> {
                            offset = Offset(x = offset.x - panStep, y = offset.y)
                            true
                        }
                        Key.DPAD_RIGHT -> {
                            offset = Offset(x = offset.x + panStep, y = offset.y)
                            true
                        }
                        Key.DPAD_UP -> {
                            offset = Offset(x = offset.x, y = offset.y - panStep)
                            true
                        }
                        Key.DPAD_DOWN -> {
                            offset = Offset(x = offset.x, y = offset.y + panStep)
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures(
                    onGestureStart = { _, _, _ -> },
                    onGestureEnd = { _, _, _ -> },
                    onPan = { _, dragAmount, _ ->
                        offset = Offset(
                            x = offset.x + dragAmount.x,
                            y = offset.y + dragAmount.y
                        )
                    },
                    onZoom = { _, center, zoomAmount, _ ->
                        val previousScale = scale
                        val targetScale = (scale * zoomAmount).coerceIn(minScale, maxScale)
                        if (targetScale != scale) {
                            scale = targetScale
                            onScaleChange?.invoke(scale)
                            val focusX = center.x
                            val focusY = center.y
                            val offsetX = (focusX - offset.x) * (1f - previousScale / targetScale)
                            val offsetY = (focusY - offset.y) * (1f - previousScale / targetScale)
                            offset = Offset(
                                x = offset.x + offsetX,
                                y = offset.y + offsetY
                            )
                        }
                    }
                )
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

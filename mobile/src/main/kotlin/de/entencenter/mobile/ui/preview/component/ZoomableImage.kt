package de.entencenter.mobile.ui.preview.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusObserver
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Painter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.FocusRequester
import androidx.compose.ui.unit.dp

@Composable
fun ZoomableImage(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    maxZoom: Float = 3f,
    minZoom: Float = 0.5f,
    contentScale: ContentScale = ContentScale.Fit,
    onZoomChange: ((Float) -> Unit)? = null,
    focusable: Boolean = true
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var isZoomed by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    Box(
        modifier = modifier
            .clipToBounds()
            .fillMaxSize()
            .focusable(focusable)
            .focusRequester(focusRequester)
            .focusObserver { focused -> isFocused = focused }
            .border(
                if (isFocused && focusable) 2.dp else 0.dp,
                Color(0xFF3B82F6),
                shape = RoundedCornerShape(4.dp)
            )
            .pointerInput(Unit) {
                detectTransformGestures(
                    onGesture = { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(minZoom, maxZoom)
                        if (newScale != scale) {
                            scale = newScale
                            isZoomed = newScale > 1f
                            if (newScale == 1f) {
                                offset = Offset.Zero
                            }
                            onZoomChange?.invoke(newScale)
                        }
                        if (isZoomed) {
                            offset += pan
                        }
                    }
                )
            }
    ) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = Alignment.Center,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            val target = if (scale == 1f) 2f.coerceIn(minZoom, maxZoom) else 1f
                            scale = target
                            isZoomed = target > 1f
                            offset = Offset.Zero
                            onZoomChange?.invoke(target)
                        },
                        onDoubleTap = {
                            val target = if (scale == 1f) 2f.coerceIn(minZoom, maxZoom) else 1f
                            scale = target
                            isZoomed = target > 1f
                            offset = Offset.Zero
                            onZoomChange?.invoke(target)
                        }
                    )
                }
        )
    }
}

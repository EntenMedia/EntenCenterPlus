package de.entencenter.mobile.ui.mediathek.component

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.shape.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.MediaItem
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsByteArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PosterImage(
    mediaItem: MediaItem?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    imageSize: Dp = 180.dp,
    contentScale: ContentScale = ContentScale.Crop
) {
    val url = mediaItem?.posterPath ?: mediaItem?.backdropPath
    val httpClient = remember { HttpClient(OkHttp) }

    var imageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var loadFailed by remember { mutableStateOf(false) }

    DisposableEffect(httpClient) {
        onDispose {
            httpClient.close()
        }
    }

    LaunchedEffect(url, httpClient) {
        imageBitmap = null
        loadFailed = false
        if (!url.isNullOrBlank()) {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    httpClient.get(url).bodyAsByteArray()
                }
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bitmap != null) {
                    imageBitmap = bitmap.asImageBitmap()
                } else {
                    loadFailed = true
                }
            } catch (e: Exception) {
                loadFailed = true
            }
        }
    }

    val painter = if (imageBitmap != null) {
        BitmapPainter(imageBitmap)
    } else {
        ColorPainter(Color(0xFFE0E0E0))
    }

    Image(
        painter = painter,
        contentDescription = mediaItem?.title,
        modifier = modifier
            .size(imageSize)
            .clip(shape),
        contentScale = contentScale,
        alignment = Alignment.Center
    )
}

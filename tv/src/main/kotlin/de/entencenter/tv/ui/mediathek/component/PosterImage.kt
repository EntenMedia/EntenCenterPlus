package de.entencenter.tv.ui.mediathek.component

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Ein einfacher, prozessweiter LRU-Cache für Poster-Bilder.
 * Begrenzt den Speicherverbrauch auf TV-Geräten mit wenig RAM.
 */
object PosterImageCache {

    private val cache: LruCache<String, ImageBitmap> = object : LruCache<String, ImageBitmap>(
        maxSize = (Runtime.getRuntime().maxMemory() / 1024 / 8).coerceAtLeast(4 * 1024).toInt()
    ) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 4) / 1024
        }
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun remove(key: String) {
        cache.remove(key)
    }

    fun clear() {
        cache.evictAll()
    }
}

/**
 * Lädt ein Bild asynchron von einer URL und liefert ein [ImageBitmap].
 */
private object PosterImageLoader {

    fun load(url: String): Flow<ImageBitmap> = flow {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 5000
        connection.readTimeout = 10000
        connection.instanceFollowRedirects = true
        connection.useCaches = false
        connection.requestMethod = "GET"

        try {
            connection.connect()
            val responseCode = connection.responseCode
            if (responseCode != 200) {
                throw RuntimeException("HTTP $responseCode for $url")
            }
            connection.inputStream.use { inputStream ->
                val bitmap = BitmapFactory.decodeStream(inputStream)
                    ?: throw RuntimeException("Could not decode image from $url")
                emit(bitmap.asImageBitmap())
            }
        } finally {
            connection.disconnect()
        }
    }.flowOn(Dispatchers.Default)
}

/**
 * Zeigt ein Poster-Bild mit integriertem Speicher-Cache an.
 *
 * @param url Die URL des Posters. Bei null oder leer wird der [placeholder] angezeigt.
 * @param contentDescription Barrierefreie Beschreibung des Bildes.
 * @param modifier Compose Modifier.
 * @param contentScale Skalierungsverhalten (Standard: [ContentScale.Crop]).
 * @param placeholder Wird während des Ladens oder bei leerer URL angezeigt.
 * @param errorPlaceholder Wird bei einem Ladefehler angezeigt.
 * @param width Feste Breite in dp (optional).
 * @param height Feste Höhe in dp (optional).
 */
@Composable
fun PosterImage(
    url: String?,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: @Composable (() -> Unit)? = null,
    errorPlaceholder: @Composable (() -> Unit)? = null,
    width: Dp? = null,
    height: Dp? = null
) {
    val imageState = remember { mutableStateOf<ImageBitmap?>(null) }
    val errorState = remember { mutableStateOf<Boolean>(false) }
    val loadingState = remember { mutableStateOf<Boolean>(false) }

    LaunchedEffect(url) {
        imageState.value = null
        errorState.value = false
        loadingState.value = false

        if (url.isNullOrBlank()) {
            return@LaunchedEffect
        }

        val cached = PosterImageCache.get(url)
        if (cached != null) {
            imageState.value = cached
            return@LaunchedEffect
        }

        loadingState.value = true
        try {
            val bitmap = PosterImageLoader.load(url).first()
            PosterImageCache.put(url, bitmap)
            imageState.value = bitmap
            errorState.value = false
        } catch (e: Exception) {
            imageState.value = null
            errorState.value = true
        } finally {
            loadingState.value = false
        }
    }

    val contentModifier = if (width == null && height == null) {
        modifier.fillMaxSize()
    } else {
        modifier
            .then(if (width != null) Modifier.width(width) else Modifier)
            .then(if (height != null) Modifier.height(height) else Modifier)
    }

    Box(
        modifier = contentModifier
    ) {
        if (imageState.value != null) {
            Image(
                bitmap = imageState.value!!,
                contentDescription = contentDescription,
                contentScale = contentScale,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            )
        } else if (loadingState.value) {
            Box(modifier = Modifier.fillMaxSize()) {
                placeholder?.invoke() ?: CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        } else if (errorState.value) {
            Box(modifier = Modifier.fillMaxSize().background(Color.LightGray)) {
                errorPlaceholder?.invoke()
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Color.LightGray)) {
                placeholder?.invoke()
            }
        }
    }
}

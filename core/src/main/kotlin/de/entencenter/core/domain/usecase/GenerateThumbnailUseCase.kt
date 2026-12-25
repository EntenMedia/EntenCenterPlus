package de.entencenter.core.domain.usecase

import de.entencenter.core.data.local.LocalCacheManager
import de.entencenter.core.data.model.ImageItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/**
 * Liefert den Rohdaten-Stream eines Bildes vom NAS.
 * Implementierungen werden in der Daten-Schicht bereitgestellt (z. B. über GalleryImageLoader).
 */
interface ThumbnailImageSource {
    suspend fun openImageStream(imageItem: ImageItem): InputStream?
}

/**
 * Ergebnis der Thumbnail-Erzeugung.
 */
sealed class GenerateThumbnailResult {
    data class Success(val thumbnailFile: File) : GenerateThumbnailResult()
    data class Error(val message: String, val exception: Exception? = null) : GenerateThumbnailResult()
    object NotFound : GenerateThumbnailResult()
}

/**
 * Löst die Thumbnail-Erstellung für ein Bild aus und cached das Ergebnis.
 * Das Originalbild wird über [ThumbnailImageSource] geöffnet, anschliessend
 * über [LocalCacheManager] als Thumbnail-Datei gespeichert und ggf. im Speicher gecacht.
 */
class GenerateThumbnailUseCase(
    private val localCacheManager: LocalCacheManager,
    private val imageSource: ThumbnailImageSource,
    private val dispatcher: CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO
) {

    private const val DEFAULT_THUMBNAIL_SIZE = 512

    suspend fun execute(
        imageItem: ImageItem,
        targetWidth: Int = DEFAULT_THUMBNAIL_SIZE,
        targetHeight: Int = DEFAULT_THUMBNAIL_SIZE
    ): GenerateThumbnailResult = withContext(dispatcher) {
        val cacheKey = buildCacheKey(imageItem, targetWidth, targetHeight)

        // Bereits im Cache vorhanden?
        val cachedFile = localCacheManager.getCachedThumbnailFile(cacheKey)
        if (cachedFile != null && cachedFile.exists()) {
            GenerateThumbnailResult.Success(cachedFile)
        } else {
            val inputStream = imageSource.openImageStream(imageItem) ?: return@withContext GenerateThumbnailResult.NotFound

            inputStream.use { stream ->
                val cached = localCacheManager.cacheThumbnail(cacheKey, stream)
                if (!cached) {
                    return@withContext GenerateThumbnailResult.Error(
                        "Thumbnail konnte nicht im Cache gespeichert werden",
                        null
                    )
                }
            }

            val thumbnailFile = localCacheManager.getCachedThumbnailFile(cacheKey)
            if (thumbnailFile == null || !thumbnailFile.exists()) {
                return@withContext GenerateThumbnailResult.Error(
                    "Thumbnail-Datei nach Erstellung nicht auffindbar",
                    null
                )
            }

            GenerateThumbnailResult.Success(thumbnailFile)
        }
    }

    private fun buildCacheKey(imageItem: ImageItem, width: Int, height: Int): String {
        return "${imageItem.path}#${width}x${height}"
    }
}

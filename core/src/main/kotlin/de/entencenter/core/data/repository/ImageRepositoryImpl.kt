package de.entencenter.core.data.repository

import android.graphics.Bitmap
import de.entencenter.core.data.local.LocalCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class GalleryFolder(
    val id: String,
    val name: String,
    val path: String,
    val imageCount: Int,
    val coverUri: String?,
    val dateModified: Long
)

data class ImageItem(
    val id: String,
    val uri: String,
    val title: String?,
    val description: String?,
    val width: Int,
    val height: Int,
    val size: Long,
    val mimeType: String,
    val dateAdded: Long,
    val folderId: String?
)

data class SlideshowSettings(
    val intervalSeconds: Int = 5,
    val repeat: Boolean = true,
    val shuffle: Boolean = false,
    val zoomEffect: Boolean = true
)

interface ImageRepository {
    fun observeGalleryFolders(): Flow<List<GalleryFolder>>
    suspend fun loadImagesInFolder(folderId: String): List<ImageItem>
    suspend fun loadImageItem(itemId: String): ImageItem?
    suspend fun searchImages(query: String): List<ImageItem>
    suspend fun cacheThumbnail(uri: String, bitmap: Bitmap): Boolean
    suspend fun getCachedThumbnailPath(uri: String): String?
    suspend fun removeCachedThumbnail(uri: String): Boolean
    suspend fun clearThumbnailCache()
    suspend fun getThumbnailCacheSizeBytes(): Long
    suspend fun getSlideshowSettings(): SlideshowSettings
    suspend fun saveSlideshowSettings(settings: SlideshowSettings)
    suspend fun isCacheAvailable(): Boolean
    suspend fun clearCache()
}

class ImageRepositoryImpl(
    private val localCacheManager: LocalCacheManager
) : ImageRepository {

    override fun observeGalleryFolders(): Flow<List<GalleryFolder>> = emptyFlow()

    override suspend fun loadImagesInFolder(folderId: String): List<ImageItem> =
        withContext(Dispatchers.IO) { emptyList() }

    override suspend fun loadImageItem(itemId: String): ImageItem? =
        withContext(Dispatchers.IO) { null }

    override suspend fun searchImages(query: String): List<ImageItem> =
        withContext(Dispatchers.IO) { emptyList() }

    override suspend fun cacheThumbnail(uri: String, bitmap: Bitmap): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                localCacheManager.saveToCache(uri, baos.toByteArray())
                true
            } catch (e: Exception) {
                false
            }
        }

    override suspend fun getCachedThumbnailPath(uri: String): String? =
        withContext(Dispatchers.IO) { localCacheManager.getCachedFile(uri)?.absolutePath }

    override suspend fun removeCachedThumbnail(uri: String): Boolean =
        withContext(Dispatchers.IO) { localCacheManager.removeFromCache(uri) }

    override suspend fun clearThumbnailCache() =
        withContext(Dispatchers.IO) { localCacheManager.clearCache() }

    override suspend fun getThumbnailCacheSizeBytes(): Long =
        withContext(Dispatchers.IO) { 0L }

    override suspend fun getSlideshowSettings(): SlideshowSettings =
        withContext(Dispatchers.IO) { SlideshowSettings() }

    override suspend fun saveSlideshowSettings(settings: SlideshowSettings) =
        withContext(Dispatchers.IO) {}

    override suspend fun isCacheAvailable(): Boolean =
        withContext(Dispatchers.IO) { true }

    override suspend fun clearCache() =
        withContext(Dispatchers.IO) { localCacheManager.clearCache() }
}

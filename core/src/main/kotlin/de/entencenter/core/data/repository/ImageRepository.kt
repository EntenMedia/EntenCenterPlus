package de.entencenter.core.data.repository

import de.entencenter.core.data.model.GalleryFolder
import de.entencenter.core.data.model.ImageItem
import de.entencenter.core.data.model.SlideshowSettings
import kotlinx.coroutines.flow.Flow

interface ImageRepository {

    // --- Galerie-Ordner ---

    fun observeGalleryFolders(nasId: String, profileId: String): Flow<List<GalleryFolder>>

    suspend fun loadGalleryFolders(nasId: String, profileId: String): List<GalleryFolder>

    suspend fun refreshGalleryFolders(nasId: String, profileId: String): List<GalleryFolder>

    // --- Bilder ---

    fun observeImagesInFolder(
        nasId: String,
        profileId: String,
        folderPath: String
    ): Flow<List<ImageItem>>

    suspend fun loadImagesInFolder(
        nasId: String,
        profileId: String,
        folderPath: String
    ): List<ImageItem>

    suspend fun loadImageItem(
        nasId: String,
        profileId: String,
        imageId: String
    ): ImageItem?

    suspend fun searchImages(
        nasId: String,
        profileId: String,
        query: String
    ): List<ImageItem>

    // --- Thumbnails ---

    suspend fun cacheThumbnail(imageId: String, data: ByteArray): Boolean

    suspend fun getCachedThumbnailPath(imageId: String): String?

    suspend fun removeCachedThumbnail(imageId: String): Boolean

    suspend fun clearThumbnailCache(): Int

    suspend fun getThumbnailCacheSizeBytes(): Long

    // --- Diashow-Einstellungen ---

    suspend fun getSlideshowSettings(nasId: String, profileId: String): SlideshowSettings

    suspend fun saveSlideshowSettings(
        nasId: String,
        profileId: String,
        settings: SlideshowSettings
    )

    // --- Cache-Verfügbarkeit ---

    suspend fun isCacheAvailable(nasId: String, profileId: String): Boolean

    suspend fun clearCache(nasId: String, profileId: String)
}

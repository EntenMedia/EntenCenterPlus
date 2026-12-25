package de.entencenter.core.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import de.entencenter.core.data.local.dao.CachedMediaItemDao
import de.entencenter.core.data.model.CachedMediaItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest

class LocalCacheManager private constructor(
    private val context: Context,
    private val cachedMediaItemDao: CachedMediaItemDao
) {

    companion object {
        @Volatile
        private var INSTANCE: LocalCacheManager? = null

        private const val MAX_THUMBNAIL_CACHE_SIZE_BYTES = 100L * 1024 * 1024 // 100 MB

        fun getInstance(
            context: Context,
            cachedMediaItemDao: CachedMediaItemDao
        ): LocalCacheManager {
            return INSTANCE ?: synchronized(this) {
                LocalCacheManager(
                    context.applicationContext,
                    cachedMediaItemDao
                ).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }

    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(calculateMemoryCacheSize()) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    private val cacheDir: File by lazy {
        File(context.cacheDir, "media_thumbnails").apply { mkdirs() }
    }

    private fun calculateMemoryCacheSize(): Int {
        val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
        return (maxMemoryKb / 8).coerceAtLeast(1024).coerceAtMost(64 * 1024)
    }

    private fun safeFileName(key: String): String {
        return MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    private fun safeCacheFile(key: String): File {
        return File(cacheDir, safeFileName(key))
    }

    // --- Katalog-Cache (Room) ---

    suspend fun cacheMediaItems(items: List<CachedMediaItem>) {
        cachedMediaItemDao.insertAll(items)
    }

    suspend fun cacheMediaItem(item: CachedMediaItem) {
        cachedMediaItemDao.insert(item)
    }

    suspend fun getCachedMediaItem(id: String): CachedMediaItem? {
        return cachedMediaItemDao.getById(id).first()
    }

    suspend fun getCachedMediaItemsByCategory(category: String): List<CachedMediaItem> {
        return cachedMediaItemDao.getByCategory(category).first()
    }

    suspend fun searchCachedMediaItems(query: String): List<CachedMediaItem> {
        return cachedMediaItemDao.search("%$query%").first()
    }

    suspend fun getCachedMediaItemsByNasAndProfile(nasId: String, profileId: String): List<CachedMediaItem> {
        return cachedMediaItemDao.getByNasAndProfile(nasId, profileId).first()
    }

    suspend fun getCachedMediaItemsByGenre(genre: String): List<CachedMediaItem> {
        return cachedMediaItemDao.getByGenre(genre).first()
    }

    suspend fun getCachedFavorites(): List<CachedMediaItem> {
        return cachedMediaItemDao.getFavorites().first()
    }

    suspend fun getCachedWatched(): List<CachedMediaItem> {
        return cachedMediaItemDao.getWatched().first()
    }

    suspend fun deleteCachedMediaItem(id: String) {
        cachedMediaItemDao.deleteById(id)
    }

    suspend fun clearCacheForNasAndProfile(nasId: String, profileId: String) {
        cachedMediaItemDao.deleteByNasAndProfile(nasId, profileId)
    }

    suspend fun clearAllCache() {
        cachedMediaItemDao.deleteAll()
    }

    suspend fun getCachedMediaItemCount(): Int {
        return cachedMediaItemDao.count()
    }

    suspend fun getCachedMediaItemCountByNasAndProfile(nasId: String, profileId: String): Int {
        return cachedMediaItemDao.countByNasAndProfile(nasId, profileId)
    }

    suspend fun getLastUpdated(nasId: String, profileId: String): Long? {
        return cachedMediaItemDao.getLastUpdated(nasId, profileId)
    }

    // --- Beobachtbare Flows für die UI ---

    fun observeAllCachedMediaItems(): Flow<List<CachedMediaItem>> {
        return cachedMediaItemDao.getAll()
    }

    fun observeCachedMediaItemsByCategory(category: String): Flow<List<CachedMediaItem>> {
        return cachedMediaItemDao.getByCategory(category)
    }

    fun observeCachedMediaItemsByNasAndProfile(nasId: String, profileId: String): Flow<List<CachedMediaItem>> {
        return cachedMediaItemDao.getByNasAndProfile(nasId, profileId)
    }

    fun observeCachedFavorites(): Flow<List<CachedMediaItem>> {
        return cachedMediaItemDao.getFavorites()
    }

    fun observeCachedWatched(): Flow<List<CachedMediaItem>> {
        return cachedMediaItemDao.getWatched()
    }

    // --- Thumbnail-Cache (Dateisystem + Speicher) ---

    suspend fun cacheThumbnail(key: String, inputStream: InputStream): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                cacheDir.mkdirs()
                val tempFile = File(cacheDir, ".${safeFileName(key)}.tmp")
                val targetFile = safeCacheFile(key)
                inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.delete()
                    return@withContext false
                }
                val bitmap = decodeScaledBitmap(targetFile.absolutePath)
                if (bitmap != null) {
                    memoryCache.put(key, bitmap)
                }
                enforceDiskSizeLimit()
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    private fun decodeScaledBitmap(path: String): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        return if (options.outWidth > 0 && options.outHeight > 0) {
            options.inSampleSize = calculateInSampleSize(options, 512, 512)
            options.inJustDecodeBounds = false
            BitmapFactory.decodeFile(path, options)
        } else null
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        val height = options.outHeight
        val width = options.outWidth
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    suspend fun getCachedThumbnailFile(key: String): File? {
        return withContext(Dispatchers.IO) {
            val file = safeCacheFile(key)
            if (file.exists()) file else null
        }
    }

    fun getCachedThumbnailBitmap(key: String): Bitmap? {
        return memoryCache.get(key)
    }

    suspend fun loadThumbnailBitmap(key: String): Bitmap? {
        return withContext(Dispatchers.IO) {
            memoryCache.get(key) ?: run {
                val file = safeCacheFile(key)
                if (file.exists()) {
                    decodeScaledBitmap(file.absolutePath).also { bitmap ->
                        if (bitmap != null) {
                            memoryCache.put(key, bitmap)
                        }
                    }
                } else {
                    null
                }
            }
        }
    }

    suspend fun removeCachedThumbnail(key: String): Boolean {
        return withContext(Dispatchers.IO) {
            val removedFromMemory = memoryCache.remove(key) != null
            val file = safeCacheFile(key)
            val removedFromDisk = file.delete()
            removedFromMemory || removedFromDisk
        }
    }

    suspend fun clearThumbnailCache(): Int {
        return withContext(Dispatchers.IO) {
            memoryCache.evictAll()
            var deleted = 0
            cacheDir.listFiles()?.forEach { file ->
                if (file.delete()) deleted++
            }
            deleted
        }
    }

    suspend fun getThumbnailCacheSizeBytes(): Long {
        return withContext(Dispatchers.IO) {
            var size = 0L
            cacheDir.listFiles()?.forEach { file ->
                size += file.length()
            }
            size
        }
    }

    private fun enforceDiskSizeLimit() {
        val files = cacheDir.listFiles() ?: return
        var totalSize = files.sumOf { it.length() }
        if (totalSize <= MAX_THUMBNAIL_CACHE_SIZE_BYTES) return

        val sorted = files.sortedBy { it.lastModified() }
        for (file in sorted) {
            if (totalSize <= MAX_THUMBNAIL_CACHE_SIZE_BYTES) break
            if (file.delete()) {
                totalSize -= file.length()
            }
        }
    }

    // --- Offline-Betrieb und Schnellstart ---

    suspend fun isCacheAvailableForNasAndProfile(nasId: String, profileId: String): Boolean {
        return withContext(Dispatchers.Default) {
            cachedMediaItemDao.countByNasAndProfile(nasId, profileId) > 0
        }
    }

    suspend fun getStaleItems(maxAgeMs: Long): List<CachedMediaItem> {
        return withContext(Dispatchers.Default) {
            cachedMediaItemDao.getAll().first().filter { it.isStale(maxAgeMs) }
        }
    }

    // --- Lebenszyklus ---

    fun shutdown() {
        memoryCache.evictAll()
    }
}

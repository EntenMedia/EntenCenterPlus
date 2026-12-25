package de.entencenter.core.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Bitmap.CompressFormat
import android.graphics.Bitmap.Config
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.LruCache
import android.util.Log
import de.entencenter.core.data.local.LocalCacheManager
import de.entencenter.core.data.local.dao.ImageDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.min

class GalleryImageLoader private constructor(
    private val context: Context,
    private val nasRepository: NasRepository,
    private val imageDao: ImageDao,
    private val localCacheManager: LocalCacheManager
) {

    private companion object {
        const val TAG = "GalleryImageLoader"
        const val MAX_THUMBNAIL_DIMENSION = 512
    }

    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(calculateMemoryCacheSize()) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    companion object {

        @Volatile
        private var INSTANCE: GalleryImageLoader? = null

        fun getInstance(
            context: Context,
            nasRepository: NasRepository,
            imageDao: ImageDao,
            localCacheManager: LocalCacheManager
        ): GalleryImageLoader {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GalleryImageLoader(
                    context.applicationContext,
                    nasRepository,
                    imageDao,
                    localCacheManager
                ).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }

    private fun calculateMemoryCacheSize(): Int {
        val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
        return (maxMemoryKb / 8).coerceAtLeast(1024).coerceAtMost(64 * 1024)
    }

    private fun cacheKey(nasId: String, path: String, dimension: Int): String {
        val source = "$nasId|$path|$dimension"
        return MessageDigest.getInstance("SHA-256").digest(source.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    private fun cacheKey(nasId: String, path: String, sizeSpec: String): String {
        val source = "$nasId|$path|$sizeSpec"
        return MessageDigest.getInstance("SHA-256").digest(source.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    // --- Ordner und Bilder auflisten ---

    suspend fun loadFolder(nasId: String, profileId: String, folderPath: String): GalleryFolder {
        return withContext(Dispatchers.IO) {
            val nasFile = nasRepository.getFileInfo(nasId, folderPath)
            val children = nasRepository.listFolder(nasId, folderPath)
            val imageCount = children.count { it.mimeType?.startsWith("image/") == true || isImageExtension(it.name) }
            val coverPath = children.firstOrNull { it.mimeType?.startsWith("image/") == true }?.path

            val lastSlash = folderPath.lastIndexOf('/')
            val parentPath = if (lastSlash > 0) folderPath.substring(0, lastSlash) else null

            GalleryFolder(
                id = "$nasId|$folderPath",
                nasId = nasId,
                profileId = profileId,
                path = folderPath,
                name = nasFile.name,
                parentPath = parentPath,
                imageCount = imageCount,
                coverImageId = coverPath,
                lastModified = nasFile.lastModified
            )
        }
    }

    suspend fun loadImages(
        nasId: String,
        profileId: String,
        folderPath: String,
        limit: Int = 50,
        offset: Int = 0
    ): List<ImageItem> {
        return withContext(Dispatchers.IO) {
            val allFiles = nasRepository.listFolder(nasId, folderPath)
            val imageFiles = allFiles
                .filter { !it.isDirectory && isImageFile(it) }
                .sortedByDescending { it.lastModified }

            val paged = if (offset >= imageFiles.size) emptyList() else imageFiles.subList(offset, (offset + limit).coerceAtMost(imageFiles.size))

            val items = paged.map { nasFile ->
                toImageItem(nasId, profileId, folderPath, nasFile)
            }

            imageDao.insertAll(items)

            items
        }
    }

    private fun isImageFile(nasFile: NasFile): Boolean {
        return nasFile.mimeType?.startsWith("image/") == true || isImageExtension(nasFile.name)
    }

    private fun isImageExtension(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") ||
            lower.endsWith(".webp") || lower.endsWith(".bmp") || lower.endsWith(".gif") ||
            lower.endsWith(".tiff") || lower.endsWith(".heic")
    }

    private fun toImageItem(
        nasId: String,
        profileId: String,
        folderPath: String,
        nasFile: NasFile
    ): ImageItem {
        val path = nasFile.path
        return ImageItem(
            id = "$nasId|$path",
            nasId = nasId,
            profileId = profileId,
            path = path,
            name = nasFile.name,
            mimeType = nasFile.mimeType ?: "image/jpeg",
            size = nasFile.size,
            width = 0,
            height = 0,
            takenAt = null,
            modifiedAt = nasFile.lastModified,
            thumbnailPath = null,
            orientation = 0,
            isFavorite = false,
            isHidden = false
        )
    }

    // --- Thumbnails laden ---

    suspend fun loadThumbnail(imageItem: ImageItem, maxDimension: Int = MAX_THUMBNAIL_DIMENSION): File? {
        val key = cacheKey(imageItem.nasId, imageItem.path, maxDimension)

        memoryCache.get(key)?.let {
            return localCacheManager.getCachedThumbnailFile(key)
        }

        val cachedFile = localCacheManager.getCachedThumbnailFile(key)
        if (cachedFile != null && cachedFile.exists()) {
            val bitmap = decodeScaledBitmap(cachedFile.absolutePath, maxDimension, maxDimension)
            if (bitmap != null) {
                memoryCache.put(key, bitmap)
            }
            return cachedFile
        }

        return withContext(Dispatchers.IO) {
            val tempFile = File(context.cacheDir, "thumb_${System.currentTimeMillis()}_${imageItem.name.hashCode()}.tmp")
            var thumbnailFile: File? = null
            try {
                nasRepository.downloadFile(imageItem.nasId, imageItem.path, tempFile)
                thumbnailFile = generateThumbnail(tempFile, maxDimension)
                if (thumbnailFile != null && thumbnailFile.exists() && thumbnailFile.length() > 0) {
                    thumbnailFile.inputStream().use { inputStream ->
                        localCacheManager.cacheThumbnail(key, inputStream)
                    }
                    val bitmap = decodeScaledBitmap(thumbnailFile.absolutePath, maxDimension, maxDimension)
                    if (bitmap != null) {
                        memoryCache.put(key, bitmap)
                    }
                    thumbnailFile.deleteRecursively()
                    return@withContext localCacheManager.getCachedThumbnailFile(key)
                } else {
                    return@withContext null
                }
            } finally {
                tempFile.deleteRecursively()
                thumbnailFile?.deleteRecursively()
            }
        }
    }

    private fun generateThumbnail(source: File, maxDimension: Int): File {
        val target = File(source.parentFile, "${source.name}.thumb")
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, options)

            var sampleSize = 1
            if (options.outHeight > maxDimension || options.outWidth > maxDimension) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while (halfHeight / sampleSize >= maxDimension && halfWidth / sampleSize >= maxDimension) {
                    sampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = sampleSize
                inJustDecodeBounds = false
                inPreferredConfig = Config.RGB_565
            }

            val bitmap = BitmapFactory.decodeFile(source.absolutePath, decodeOptions) ?: return target
            val orientedBitmap = applyOrientation(bitmap, source.absolutePath)
            val scaled = if (orientedBitmap.width > maxDimension || orientedBitmap.height > maxDimension) {
                val scale = maxDimension.toFloat() / max(orientedBitmap.width, orientedBitmap.height)
                val targetWidth = (orientedBitmap.width * scale).toInt().coerceAtLeast(1)
                val targetHeight = (orientedBitmap.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(orientedBitmap, targetWidth, targetHeight, true)
            } else {
                orientedBitmap
            }

            FileOutputStream(target).use { out ->
                scaled.compress(CompressFormat.JPEG, 85, out)
            }

            if (scaled !== orientedBitmap) scaled.recycle()
            if (orientedBitmap !== bitmap) orientedBitmap.recycle()
            bitmap.recycle()
            target
        } catch (e: Exception) {
            Log.w(TAG, "Thumbnail-Erstellung fehlgeschlagen für ${source.absolutePath}", e)
            target
        }
    }

    private fun applyOrientation(bitmap: Bitmap, filePath: String): Bitmap {
        return try {
            ExifInterface(filePath).run {
                val orientation = getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> rotateBitmap(bitmap, 90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> rotateBitmap(bitmap, 180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> rotateBitmap(bitmap, 270f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> transposeBitmap(bitmap)
                    ExifInterface.ORIENTATION_TRANSVERSE -> transverseBitmap(bitmap)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> flipHorizontalBitmap(bitmap)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> flipVerticalBitmap(bitmap)
                    else -> bitmap
                }
            }
        } catch (e: Exception) {
            bitmap
        }
    }

    private fun rotateBitmap(bitmap: Bitmap, angle: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(angle) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun transposeBitmap(bitmap: Bitmap): Bitmap {
        val matrix = Matrix().apply { setScale(1f, -1f); postRotate(90f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun transverseBitmap(bitmap: Bitmap): Bitmap {
        val matrix = Matrix().apply { setScale(-1f, 1f); postRotate(90f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun flipHorizontalBitmap(bitmap: Bitmap): Bitmap {
        val matrix = Matrix().apply { setScale(-1f, 1f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun flipVerticalBitmap(bitmap: Bitmap): Bitmap {
        val matrix = Matrix().apply { setScale(1f, -1f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    // --- Vorschau-Bitmap laden ---

    suspend fun loadBitmap(imageItem: ImageItem, maxWidth: Int, maxHeight: Int): Bitmap? {
        val key = cacheKey(imageItem.nasId, imageItem.path, "$maxWidth|$maxHeight")
        memoryCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val tempFile = File(context.cacheDir, "preview_${System.currentTimeMillis()}.tmp")
            try {
                nasRepository.downloadFile(imageItem.nasId, imageItem.path, tempFile)
                val bitmap = decodeScaledBitmap(tempFile.absolutePath, maxWidth, maxHeight)
                if (bitmap != null) {
                    memoryCache.put(key, bitmap)
                }
                bitmap
            } finally {
                tempFile.deleteRecursively()
            }
        }
    }

    private fun decodeScaledBitmap(filePath: String, maxWidth: Int, maxHeight: Int): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, options)

            var sampleSize = 1
            if (options.outHeight > maxHeight || options.outWidth > maxWidth) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while (halfHeight / sampleSize >= maxHeight && halfWidth / sampleSize >= maxWidth) {
                    sampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = sampleSize
                inJustDecodeBounds = false
                inPreferredConfig = Config.RGB_565
            }

            val bitmap = BitmapFactory.decodeFile(filePath, decodeOptions) ?: return null
            val oriented = applyOrientation(bitmap, filePath)
            val scaled = if (oriented.width > maxWidth || oriented.height > maxHeight) {
                val scale = min(maxWidth.toFloat() / oriented.width, maxHeight.toFloat() / oriented.height)
                val targetWidth = (oriented.width * scale).toInt().coerceAtLeast(1)
                val targetHeight = (oriented.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(oriented, targetWidth, targetHeight, true)
            } else {
                oriented
            }

            if (scaled !== oriented) scaled.recycle()
            if (oriented !== bitmap) oriented.recycle()
            bitmap.recycle()
            scaled
        } catch (e: Exception) {
            Log.w(TAG, "Bitmap-Dekodierung fehlgeschlagen für $filePath", e)
            null
        }
    }
}

data class NasFile(
    val path: String,
    val name: String,
    val mimeType: String?,
    val size: Long,
    val lastModified: Long,
    val isDirectory: Boolean
)

interface NasRepository {
    suspend fun getFileInfo(nasId: String, path: String): NasFile
    suspend fun listFolder(nasId: String, folderPath: String): List<NasFile>
    suspend fun downloadFile(nasId: String, path: String, dest: File)
}

data class GalleryFolder(
    val id: String,
    val nasId: String,
    val profileId: String,
    val path: String,
    val name: String,
    val parentPath: String?,
    val imageCount: Int,
    val coverImageId: String?,
    val lastModified: Long
)

data class ImageItem(
    val id: String,
    val nasId: String,
    val profileId: String,
    val path: String,
    val name: String,
    val mimeType: String,
    val size: Long,
    val width: Int,
    val height: Int,
    val takenAt: Long?,
    val modifiedAt: Long,
    val thumbnailPath: String?,
    val orientation: Int,
    val isFavorite: Boolean,
    val isHidden: Boolean
)

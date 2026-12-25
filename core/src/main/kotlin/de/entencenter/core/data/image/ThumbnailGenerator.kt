package de.entencenter.core.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream

class ThumbnailGenerator private constructor(
    private val context: Context,
    private val defaultMaxWidth: Int = 512,
    private val defaultMaxHeight: Int = 512,
    private val memoryCacheMaxSizeKb: Int = 16 * 1024,
    private val jpegQuality: Int = 85
) {

    private val thumbnailDir: File = File(context.cacheDir, "thumbnails").apply {
        mkdirs()
    }

    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(memoryCacheMaxSizeKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: ThumbnailGenerator? = null

        fun getInstance(
            context: Context
        ): ThumbnailGenerator {
            return INSTANCE ?: synchronized(this) {
                ThumbnailGenerator(
                    context.applicationContext
                ).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }

    /**
     * Erzeugt ein herunterskaliertes Thumbnail (inkl. EXIF-Ausrichtung) aus einem [InputStream]
     * und speichert nur das kompakte JPEG im lokalen Cache.
     */
    suspend fun generateThumbnail(
        inputStream: InputStream,
        key: String,
        maxWidth: Int = defaultMaxWidth,
        maxHeight: Int = defaultMaxHeight
    ): Bitmap? {
        return withContext(Dispatchers.IO) {
            val cached = memoryCache.get(key)
            if (cached != null) {
                return@withContext cached
            }

            val diskFile = getCachedThumbnailFile(key)
            val bitmap = if (diskFile != null && diskFile.exists()) {
                decodeScaledBitmap(diskFile.absolutePath, maxWidth, maxHeight)
            } else {
                val tempFile = createTempFileFromStream(inputStream)
                if (tempFile == null) {
                    null
                } else {
                    try {
                        val scaled = decodeScaledBitmap(tempFile.absolutePath, maxWidth, maxHeight)
                        if (scaled == null) {
                            null
                        } else {
                            storeScaledBitmap(key, scaled)
                            scaled
                        }
                    } finally {
                        tempFile.delete()
                    }
                }
            }

            bitmap?.let { memoryCache.put(key, it) }
            bitmap
        }
    }

    /**
     * Erzeugt ein herunterskaliertes Thumbnail (inkl. EXIF-Ausrichtung) aus einer Datei
     * und speichert nur das kompakte JPEG im lokalen Cache.
     */
    suspend fun generateThumbnail(
        sourceFile: File,
        key: String,
        maxWidth: Int = defaultMaxWidth,
        maxHeight: Int = defaultMaxHeight
    ): Bitmap? {
        return withContext(Dispatchers.IO) {
            if (!sourceFile.exists()) {
                return@withContext null
            }

            val cached = memoryCache.get(key)
            if (cached != null) {
                return@withContext cached
            }

            val diskFile = getCachedThumbnailFile(key)
            val bitmap = if (diskFile != null && diskFile.exists()) {
                decodeScaledBitmap(diskFile.absolutePath, maxWidth, maxHeight)
            } else {
                val scaled = decodeScaledBitmap(sourceFile.absolutePath, maxWidth, maxHeight)
                if (scaled == null) {
                    null
                } else {
                    storeScaledBitmap(key, scaled)
                    scaled
                }
            }

            bitmap?.let { memoryCache.put(key, it) }
            bitmap
        }
    }

    /**
     * Erzeugt ein Thumbnail aus einem Content-URI (z. B. aus dem Dateiauswahldialog).
     */
    suspend fun generateThumbnail(
        uri: Uri,
        key: String,
        maxWidth: Int = defaultMaxWidth,
        maxHeight: Int = defaultMaxHeight
    ): Bitmap? {
        return withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri).use { input ->
                input?.let { generateThumbnail(it, key, maxWidth, maxHeight) } ?: null
            }
        }
    }

    /**
     * Gibt ein bereits im Arbeitsspeicher oder auf dem Cache-Dateisystem vorhandenes Thumbnail zurück.
     */
    suspend fun getCachedThumbnail(
        key: String,
        maxWidth: Int = defaultMaxWidth,
        maxHeight: Int = defaultMaxHeight
    ): Bitmap? {
        return withContext(Dispatchers.IO) {
            memoryCache.get(key) ?: run {
                getCachedThumbnailFile(key)?.let { file ->
                    if (file.exists()) {
                        decodeScaledBitmap(file.absolutePath, maxWidth, maxHeight).also { bitmap ->
                            if (bitmap != null) {
                                memoryCache.put(key, bitmap)
                            }
                        }
                    } else {
                        null
                    }
                } ?: null
            }
        }
    }

    /**
     * Gibt ein Thumbnail zurück, das sich bereits im Arbeitsspeicher befindet, ohne IO zu blockieren.
     */
    fun getCachedThumbnailSync(key: String): Bitmap? {
        return memoryCache.get(key)
    }

    /**
     * Gibt die Cache-Datei für einen Schlüssel zurück, falls vorhanden.
     */
    suspend fun getCachedThumbnailFile(key: String): File? {
        return withContext(Dispatchers.IO) {
            File(thumbnailDir, "$key.jpg").takeIf { it.exists() }
        }
    }

    /**
     * Entfernt ein Thumbnail aus dem Arbeitsspeicher und vom Cache-Dateisystem.
     */
    suspend fun removeThumbnail(key: String): Boolean {
        return withContext(Dispatchers.IO) {
            val removedFromMemory = memoryCache.remove(key) != null
            val removedFromDisk = removeCachedThumbnail(key)
            removedFromMemory || removedFromDisk
        }
    }

    /**
     * Leert den gesamten Thumbnail-Cache (Arbeitsspeicher und Dateisystem).
     */
    suspend fun clearThumbnailCache(): Int {
        return withContext(Dispatchers.IO) {
            memoryCache.evictAll()
            var count = 0
            thumbnailDir.listFiles()?.forEach { file ->
                if (file.delete()) {
                    count++
                }
            }
            count
        }
    }

    /**
     * Gibt die aktuelle Größe des Thumbnail-Cache-Dateisystems in Bytes zurück.
     */
    suspend fun getThumbnailCacheSizeBytes(): Long {
        return withContext(Dispatchers.IO) {
            var size = 0L
            thumbnailDir.listFiles()?.forEach { file ->
                size += file.length()
            }
            size
        }
    }

    private fun createTempFileFromStream(inputStream: InputStream): File? {
        return try {
            val tempFile = File.createTempFile("thumb_src", ".tmp", context.cacheDir)
            inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }
            tempFile
        } catch (e: Exception) {
            null
        }
    }

    private fun storeScaledBitmap(key: String, bitmap: Bitmap): Boolean {
        return try {
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                val bytes = out.toByteArray()
                File(thumbnailDir, "$key.jpg").outputStream().use { fos ->
                    fos.write(bytes)
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun removeCachedThumbnail(key: String): Boolean {
        return File(thumbnailDir, "$key.jpg").delete()
    }

    private fun decodeScaledBitmap(path: String, maxWidth: Int, maxHeight: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        return if (options.outWidth > 0 && options.outHeight > 0) {
            options.inSampleSize = calculateInSampleSize(options, maxWidth, maxHeight)
            options.inJustDecodeBounds = false
            val bitmap = BitmapFactory.decodeFile(path, options)
            if (bitmap == null) null
            else {
                applyExifOrientation(path, bitmap)?.let { rotated ->
                    if (rotated != bitmap) {
                        bitmap.recycle()
                    }
                    rotated
                } ?: bitmap
            }
        } else null
    }

    private fun applyExifOrientation(path: String, bitmap: Bitmap): Bitmap? {
        return try {
            ExifInterface(path).run {
                val orientation = getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                val matrix = Matrix()
                when (orientation) {
                    ExifInterface.ORIENTATION_NORMAL -> bitmap
                    ExifInterface.ORIENTATION_ROTATE_90 -> {
                        matrix.setRotate(90f, bitmap.width / 2f, bitmap.height / 2f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    ExifInterface.ORIENTATION_ROTATE_180 -> {
                        matrix.setRotate(180f, bitmap.width / 2f, bitmap.height / 2f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    ExifInterface.ORIENTATION_ROTATE_270 -> {
                        matrix.setRotate(270f, bitmap.width / 2f, bitmap.height / 2f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                        matrix.setScale(-1f, 1f)
                        matrix.postTranslate(bitmap.width.toFloat(), 0f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                        matrix.setScale(1f, -1f)
                        matrix.postTranslate(0f, bitmap.height.toFloat())
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    ExifInterface.ORIENTATION_TRANSPOSE -> {
                        matrix.setRotate(90f)
                        matrix.postScale(-1f, 1f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    ExifInterface.ORIENTATION_TRANSVERSE -> {
                        matrix.setRotate(270f)
                        matrix.postScale(-1f, 1f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    else -> bitmap
                }
            }
        } catch (e: Exception) {
            bitmap
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}

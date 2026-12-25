package de.entencenter.core.data.image

import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import kotlin.coroutines.CoroutineContext
import kotlin.text.Charsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CoverLoader private constructor(
    private val context: Context,
    private val memoryCache: LruCache<String, Bitmap>,
    private val diskCache: DiskCache,
    private val ioContext: CoroutineContext,
    private val decodeContext: CoroutineContext
) {

    companion object {
        private const val CONNECT_TIMEOUT_MS = 5_000
        private const val READ_TIMEOUT_MS = 10_000

        fun create(context: Context): CoverLoader {
            val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
            val cacheSizeKb = maxMemoryKb / 8
            val memoryCache = object : LruCache<String, Bitmap>(cacheSizeKb) {
                override fun sizeOf(key: String, value: Bitmap): Int {
                    return value.byteCount / 1024
                }
            }
            val diskCacheDir = File(context.cacheDir, "covers")
            val diskCache = DiskCache(diskCacheDir, 50L * 1024 * 1024)
            return CoverLoader(
                context = context.applicationContext,
                memoryCache = memoryCache,
                diskCache = diskCache,
                ioContext = Dispatchers.IO,
                decodeContext = Dispatchers.Default
            )
        }
    }

    suspend fun load(url: String): Bitmap? {
        require(url.isNotBlank()) { "URL darf nicht leer sein" }
        val key = md5(url)

        // 1. Speicher-Cache
        memoryCache.get(key)?.let { return it }

        // 2. Festplatten-Cache
        diskCache.get(key)?.let { file ->
            if (file.exists()) {
                val bitmap = withContext(decodeContext) {
                    decodeFile(file)
                }
                if (bitmap != null) {
                    memoryCache.put(key, bitmap)
                    return bitmap
                } else {
                    diskCache.remove(key)
                }
            }
        }

        // 3. Netzwerk
        return withContext(ioContext) {
            downloadBitmap(url)?.let { bitmap ->
                diskCache.put(key, bitmap)
                memoryCache.put(key, bitmap)
                bitmap
            }
        }
    }

    suspend fun loadFile(file: File, cacheKey: String? = null): Bitmap? {
        return withContext(decodeContext) {
            val bitmap = decodeFile(file)
            if (bitmap != null && cacheKey != null) {
                memoryCache.put(cacheKey, bitmap)
            }
            bitmap
        }
    }

    fun getFromMemoryCache(url: String): Bitmap? {
        return memoryCache.get(md5(url))
    }

    fun putToMemoryCache(url: String, bitmap: Bitmap) {
        memoryCache.put(md5(url), bitmap)
    }

    fun removeFromMemoryCache(url: String) {
        memoryCache.remove(md5(url))
    }

    fun clearMemoryCache() {
        memoryCache.evictAll()
    }

    suspend fun clearDiskCache() {
        withContext(ioContext) {
            diskCache.clear()
        }
    }

    fun trimMemory(level: Int) {
        when (level) {
            ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> memoryCache.evictAll()
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE,
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW,
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                memoryCache.trimToSize(memoryCache.size() / 2)
            }
        }
    }

    private suspend fun downloadBitmap(urlString: String): Bitmap? {
        var connection: HttpURLConnection? = null
        var inputStream: InputStream? = null
        return try {
            val url = URL(urlString)
            connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "EntenCenterPlus/1.0")
            connection.doInput = true
            connection.connect()

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                inputStream = connection.inputStream
                val buffered = BufferedInputStream(inputStream, 8 * 1024)
                val tempFile = File.createTempFile("cover_download", ".tmp", context.cacheDir)
                try {
                    copyToFile(buffered, tempFile)
                    decodeFile(tempFile)
                } finally {
                    tempFile.delete()
                }
            }
        } catch (e: Exception) {
            null
        } finally {
            inputStream?.close()
            connection?.disconnect()
        }
    }

    private fun decodeFile(file: File): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, options)
        } catch (e: Exception) {
            null
        }
    }

    private fun copyToFile(input: InputStream, file: File) {
        var output: OutputStream? = null
        try {
            output = FileOutputStream(file)
            val buffer = ByteArray(8 * 1024)
            var read: Int
            while (true) {
                read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
            }
            output.flush()
        } finally {
            output?.close()
        }
    }

    private fun md5(text: String): String {
        return try {
            val digest = MessageDigest.getInstance("MD5")
            val bytes = digest.digest(text.toByteArray(Charsets.UTF_8))
            bytes.joinToString("") { "%02x".format(it) }
        } catch (e: NoSuchAlgorithmException) {
            text.hashCode().toString()
        }
    }

    private class DiskCache(
        private val directory: File,
        private val maxSizeBytes: Long
    ) {
        init {
            directory.mkdirs()
        }

        fun get(key: String): File? {
            val file = File(directory, key)
            return if (file.exists()) file else null
        }

        fun put(key: String, bitmap: Bitmap) {
            val file = File(directory, key)
            var output: FileOutputStream? = null
            try {
                output = FileOutputStream(file)
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
                output.flush()
                evictIfNeeded()
            } catch (e: Exception) {
                // Cache-Schreibfehler werden ignoriert, der Ladevorgang war dennoch erfolgreich.
            } finally {
                output?.close()
            }
        }

        fun remove(key: String) {
            File(directory, key).delete()
        }

        fun clear() {
            directory.listFiles()?.forEach { it.delete() }
        }

        fun size(): Long {
            return directory.listFiles()?.fold(0L) { acc, file -> acc + file.length() } ?: 0L
        }

        private fun evictIfNeeded() {
            var currentSize = size()
            if (currentSize <= maxSizeBytes) return

            val files = directory.listFiles() ?: return
            files.sortBy { it.lastModified() }

            for (file in files) {
                if (currentSize <= maxSizeBytes) break
                currentSize -= file.length()
                file.delete()
            }
        }
    }
}

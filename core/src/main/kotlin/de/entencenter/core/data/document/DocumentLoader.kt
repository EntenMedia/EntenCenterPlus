package de.entencenter.core.data.document

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import de.entencenter.core.data.local.LocalCacheManager
import de.entencenter.core.data.model.DocumentItem
import de.entencenter.core.data.model.DocumentPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Collections
import java.util.LinkedHashMap
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.NodeList

private const val MAX_CACHED_PAGES = 24
private const val TEMP_COPY_BUFFER_SIZE = 32 * 1024

data class DocumentStream(
    val documentId: String,
    val mimeType: String,
    val inputStream: InputStream,
    val tempFile: File?,
    private val closer: () -> Unit
) {
    fun close() {
        closer.invoke()
    }
}

interface NasRepository {
    fun openInputStream(path: String): InputStream
}

class DocumentLoader private constructor(
    private val context: Context,
    private val nasRepository: NasRepository,
    private val cacheManager: LocalCacheManager
) {

    private val openStreams: MutableMap<String, DocumentStream> =
        Collections.synchronizedMap(LinkedHashMap<String, DocumentStream>()) as MutableMap<String, DocumentStream>
    private val pageBitmaps: MutableMap<String, Bitmap> =
        Collections.synchronizedMap(LinkedHashMap<String, Bitmap>()) as MutableMap<String, Bitmap>

    companion object {
        @Volatile
        private var INSTANCE: DocumentLoader? = null

        fun getInstance(
            context: Context,
            nasRepository: NasRepository,
            cacheManager: LocalCacheManager
        ): DocumentLoader {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DocumentLoader(context.applicationContext, nasRepository, cacheManager).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            synchronized(this) {
                INSTANCE?.shutdown()
                INSTANCE = null
            }
        }
    }

    private fun shutdown() {
        synchronized(openStreams) {
            openStreams.keys.toList().forEach { key ->
                openStreams[key]?.close()
            }
            openStreams.clear()
        }
        synchronized(pageBitmaps) {
            pageBitmaps.values.forEach { it.recycle() }
            pageBitmaps.clear()
        }
    }

    private fun evictOldestPageBitmapIfNeeded() {
        synchronized(pageBitmaps) {
            while (pageBitmaps.size > MAX_CACHED_PAGES) {
                val oldestKey = pageBitmaps.keys.firstOrNull() ?: break
                oldestKey?.let { key ->
                    pageBitmaps[key]?.recycle()
                    pageBitmaps.remove(key)
                }
            }
        }
    }

    suspend fun openDocument(item: DocumentItem): DocumentStream {
        return withContext(Dispatchers.IO) {
            val path = item.path
            val mime = item.mimeType
            val stream = nasRepository.openInputStream(path)

            var tempFile: File? = null
            var effectiveStream: InputStream = stream

            if (mime.equals("application/pdf", ignoreCase = true)) {
                tempFile = copyToTempFile(item, stream, ".pdf")
                stream.close()
                effectiveStream = FileInputStream(tempFile)
            }

            DocumentStream(
                documentId = item.id,
                mimeType = mime,
                inputStream = effectiveStream,
                tempFile = tempFile,
                closer = {
                    effectiveStream.close()
                    tempFile?.delete()
                }
            )
        }
    }

    private fun copyToTempFile(item: DocumentItem, input: InputStream, suffix: String): File {
        val tempFile = File.createTempFile("doc_${item.id}", suffix, context.cacheDir)
        input.use { src ->
            FileOutputStream(tempFile).use { dst ->
                src.copyTo(dst, TEMP_COPY_BUFFER_SIZE)
            }
        }
        return tempFile
    }
}

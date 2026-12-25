package de.entencenter.core.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import de.entencenter.core.data.local.LocalCacheManager
import de.entencenter.core.data.local.dao.DocumentDao
import de.entencenter.core.data.model.DocumentItem
import de.entencenter.core.data.model.DocumentPage
import de.entencenter.core.data.document.DocumentLoader
import de.entencenter.core.data.document.OfficeDocumentRenderer
import de.entencenter.core.data.document.PdfDocumentRenderer
import de.entencenter.core.network.NasClient
import de.entencenter.core.security.CredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

interface DocumentRepository {
    fun getDocuments(): Flow<List<DocumentItem>>
    fun getDocument(documentId: String): Flow<DocumentItem?>
    fun searchDocuments(query: String): Flow<List<DocumentItem>>
    fun getDocumentPages(documentId: String): Flow<List<DocumentPage>>
    fun renderDocumentPage(documentId: String, pageNumber: Int, width: Int, height: Int): Flow<Bitmap?>
    fun loadDocumentFromNas(uri: String): Flow<DocumentItem>
    fun cacheDocument(item: DocumentItem): suspend Unit
    fun removeDocument(documentId: String): suspend Unit
    fun getDocumentFileHash(file: File): String
    fun prefetchDocumentPages(documentId: String): suspend Unit
}

@Singleton
class DocumentRepositoryImpl @Inject constructor(
    private val context: Context,
    private val documentLoader: DocumentLoader,
    private val pdfRenderer: PdfDocumentRenderer,
    private val officeRenderer: OfficeDocumentRenderer,
    private val documentDao: DocumentDao,
    private val localCacheManager: LocalCacheManager,
    private val nasClient: NasClient,
    private val credentialStore: CredentialStore
) : DocumentRepository {

    override fun getDocuments(): Flow<List<DocumentItem>> =
        documentDao.getAllDocuments().flowOn(Dispatchers.Default)

    override fun getDocument(documentId: String): Flow<DocumentItem?> =
        documentDao.getDocumentById(documentId).flowOn(Dispatchers.Default)

    override fun searchDocuments(query: String): Flow<List<DocumentItem>> =
        documentDao.searchDocuments(query).flowOn(Dispatchers.Default)

    override fun getDocumentPages(documentId: String): Flow<List<DocumentPage>> =
        documentDao.getPagesForDocument(documentId).flowOn(Dispatchers.Default)

    override fun renderDocumentPage(
        documentId: String,
        pageNumber: Int,
        width: Int,
        height: Int
    ): Flow<Bitmap?> = flow {
        val document = getDocument(documentId).first()
        if (document == null) {
            emit(null)
        } else {
            val bitmap = withContext(Dispatchers.Default) {
                renderPage(document, pageNumber, width, height)
            }
            emit(bitmap)
        }
    }.flowOn(Dispatchers.Default)

    override fun loadDocumentFromNas(uri: String): Flow<DocumentItem> = flow {
        val credentials = credentialStore.getCredentialsForUri(uri)
        val inputStream: InputStream = nasClient.openStream(uri, credentials)
        inputStream.use { stream ->
            val cachedFile = localCacheManager.cacheStream(stream, uri)
            val documentItem = documentLoader.loadDocument(cachedFile, uri)
            documentDao.insertDocument(documentItem)
            emit(documentItem)
        }
    }.flowOn(Dispatchers.Default)

    override suspend fun cacheDocument(item: DocumentItem) {
        documentDao.insertDocument(item)
    }

    override suspend fun removeDocument(documentId: String) {
        documentDao.deleteDocument(documentId)
    }

    override fun getDocumentFileHash(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    override suspend fun prefetchDocumentPages(documentId: String) {
        val pages = getDocumentPages(documentId).first()
        withContext(Dispatchers.Default) {
            pages.forEach { page ->
                val document = getDocument(page.documentId).first()
                if (document != null) {
                    renderPage(document, page.pageNumber, 1024, 1024)
                }
            }
        }
    }

    private fun renderPage(
        document: DocumentItem,
        pageNumber: Int,
        width: Int,
        height: Int
    ): Bitmap? {
        return when (document.mimeType) {
            "application/pdf" -> pdfRenderer.renderPage(document.localPath, pageNumber, width, height)
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation" ->
                officeRenderer.renderPage(document.localPath, pageNumber, width, height)
            else -> Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        }
    }
}

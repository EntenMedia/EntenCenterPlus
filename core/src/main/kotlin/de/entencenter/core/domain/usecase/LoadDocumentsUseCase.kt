package de.entencenter.core.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.ConcurrentHashMap

sealed class DocumentLoadResult {
    data class Success(
        val documents: List<DocumentItem>,
        val totalCount: Int,
        val offset: Int,
        val limit: Int
    ) : DocumentLoadResult()

    data class Error(
        val exception: Throwable,
        val cachedDocuments: List<DocumentItem> = emptyList()
    ) : DocumentLoadResult()

    object Loading : DocumentLoadResult()
}

enum class DocumentSortField {
    NAME, DATE_MODIFIED, SIZE, MIME_TYPE
}

data class DocumentLoadParams(
    val nasId: String,
    val profileId: String,
    val folderPath: String? = null,
    val query: String? = null,
    val mimeTypes: Set<String>? = null,
    val sortField: DocumentSortField = DocumentSortField.NAME,
    val sortAscending: Boolean = true,
    val limit: Int = 50,
    val offset: Int = 0
)

data class DocumentItem(
    val id: String,
    val nasId: String,
    val profileId: String,
    val folderPath: String?,
    val name: String,
    val size: Long,
    val mimeType: String,
    val lastModified: Long,
    val url: String?,
    val thumbnailUrl: String?,
    val isFavorite: Boolean = false,
    val userRating: Float = 0f,
    val isSeen: Boolean = false
)

data class DocumentPage(
    val documents: List<DocumentItem>,
    val totalCount: Int,
    val offset: Int,
    val limit: Int
)

interface DocumentRepository {
    suspend fun loadDocuments(
        nasId: String,
        profileId: String,
        folderPath: String?,
        query: String?,
        mimeTypes: Set<String>?,
        sortField: DocumentSortField,
        sortAscending: Boolean,
        limit: Int,
        offset: Int
    ): DocumentPage

    suspend fun observeDocuments(
        nasId: String,
        profileId: String,
        folderPath: String?,
        query: String?,
        mimeTypes: Set<String>?,
        sortField: DocumentSortField,
        sortAscending: Boolean
    ): Flow<List<DocumentItem>>

    suspend fun getCachedDocuments(
        nasId: String,
        profileId: String,
        folderPath: String?
    ): List<DocumentItem>

    suspend fun refreshDocumentCache(
        nasId: String,
        profileId: String,
        folderPath: String?
    ): Int
}

class DocumentRepositoryImpl @Inject constructor() : DocumentRepository {

    private val cache = ConcurrentHashMap<String, MutableList<DocumentItem>>()

    private fun cacheKey(nasId: String, profileId: String, folderPath: String?): String =
        "$nasId|$profileId|${folderPath ?: ""}"

    override suspend fun loadDocuments(
        nasId: String,
        profileId: String,
        folderPath: String?,
        query: String?,
        mimeTypes: Set<String>?,
        sortField: DocumentSortField,
        sortAscending: Boolean,
        limit: Int,
        offset: Int
    ): DocumentPage {
        val all = getCachedDocuments(nasId, profileId, folderPath)
        val filtered = all.filter { item ->
            (query == null || item.name.contains(query, ignoreCase = true)) &&
                (mimeTypes == null || mimeTypes.contains(item.mimeType))
        }
        val sorted = when (sortField) {
            DocumentSortField.NAME -> filtered.sortedBy { it.name }
            DocumentSortField.DATE_MODIFIED -> filtered.sortedBy { it.lastModified }
            DocumentSortField.SIZE -> filtered.sortedBy { it.size }
            DocumentSortField.MIME_TYPE -> filtered.sortedBy { it.mimeType }
        }.let { if (sortAscending) it else it.reversed() }
        val from = offset.coerceIn(0, sorted.size)
        val to = (from + limit).coerceAtMost(sorted.size)
        val page = sorted.subList(from, to)
        return DocumentPage(documents = page, totalCount = filtered.size, offset = from, limit = limit)
    }

    override suspend fun observeDocuments(
        nasId: String,
        profileId: String,
        folderPath: String?,
        query: String?,
        mimeTypes: Set<String>?,
        sortField: DocumentSortField,
        sortAscending: Boolean
    ): Flow<List<DocumentItem>> = flow {
        val key = cacheKey(nasId, profileId, folderPath)
        val list = cache[key]?.toList() ?: emptyList()
        emit(list)
    }.flowOn(Dispatchers.IO)

    override suspend fun getCachedDocuments(
        nasId: String,
        profileId: String,
        folderPath: String?
    ): List<DocumentItem> {
        return cache[cacheKey(nasId, profileId, folderPath)]?.toList() ?: emptyList()
    }

    override suspend fun refreshDocumentCache(
        nasId: String,
        profileId: String,
        folderPath: String?
    ): Int {
        val key = cacheKey(nasId, profileId, folderPath)
        cache.remove(key)
        return 0
    }
}

class LoadDocumentsUseCase @Inject constructor(
    private val documentRepository: DocumentRepository
) {

    suspend fun invoke(params: DocumentLoadParams): DocumentLoadResult {
        return withContext(Dispatchers.IO) {
            try {
                val page = documentRepository.loadDocuments(
                    nasId = params.nasId,
                    profileId = params.profileId,
                    folderPath = params.folderPath,
                    query = params.query,
                    mimeTypes = params.mimeTypes,
                    sortField = params.sortField,
                    sortAscending = params.sortAscending,
                    limit = params.limit,
                    offset = params.offset
                )
                DocumentLoadResult.Success(
                    documents = page.documents,
                    totalCount = page.totalCount,
                    offset = page.offset,
                    limit = page.limit
                )
            } catch (e: Exception) {
                val cached = documentRepository.getCachedDocuments(
                    nasId = params.nasId,
                    profileId = params.profileId,
                    folderPath = params.folderPath
                )
                DocumentLoadResult.Error(exception = e, cachedDocuments = cached)
            }
        }
    }

    fun observe(params: DocumentLoadParams): Flow<DocumentLoadResult> = callbackFlow {
        try {
            offer(DocumentLoadResult.Loading)
            documentRepository.observeDocuments(
                nasId = params.nasId,
                profileId = params.profileId,
                folderPath = params.folderPath,
                query = params.query,
                mimeTypes = params.mimeTypes,
                sortField = params.sortField,
                sortAscending = params.sortAscending
            ).collect { list ->
                offer(
                    DocumentLoadResult.Success(
                        documents = list,
                        totalCount = list.size,
                        offset = 0,
                        limit = list.size
                    )
                )
            }
        } catch (e: Exception) {
            val cached = documentRepository.getCachedDocuments(
                nasId = params.nasId,
                profileId = params.profileId,
                folderPath = params.folderPath
            )
            offer(DocumentLoadResult.Error(exception = e, cachedDocuments = cached))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun refreshCache(
        nasId: String,
        profileId: String,
        folderPath: String? = null
    ): Int {
        return withContext(Dispatchers.IO) {
            documentRepository.refreshDocumentCache(
                nasId = nasId,
                profileId = profileId,
                folderPath = folderPath
            )
        }
    }
}

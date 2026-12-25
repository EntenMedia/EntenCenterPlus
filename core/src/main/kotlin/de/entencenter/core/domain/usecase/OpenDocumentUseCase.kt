package de.entencenter.core.domain.usecase

import de.entencenter.core.data.document.model.DocumentItem
import de.entencenter.core.data.document.repository.DocumentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

class OpenDocumentUseCase @Inject constructor(
    private val documentRepository: DocumentRepository
) {

    data class OpenedDocument(
        val documentItem: DocumentItem,
        val currentPage: Int,
        val totalPages: Int,
        val zoomLevel: Float,
        val offsetX: Float,
        val offsetY: Float
    )

    private val _openedDocument = MutableStateFlow<OpenedDocument?>(null)
    val openedDocument: Flow<OpenedDocument?> = _openedDocument.asStateFlow()

    suspend fun openDocument(documentItem: DocumentItem): OpenedDocument {
        val totalPages = documentRepository.getPageCount(documentItem.id)
        val savedPosition = documentRepository.loadPagePosition(documentItem.id)

        val page = if (savedPosition != null) {
            savedPosition.pageNumber.coerceIn(1, totalPages.coerceAtLeast(1))
        } else {
            1
        }
        val zoom = savedPosition?.zoomLevel ?: 1f
        val offsetX = savedPosition?.offsetX ?: 0f
        val offsetY = savedPosition?.offsetY ?: 0f

        val opened = OpenedDocument(
            documentItem = documentItem,
            currentPage = page,
            totalPages = totalPages.coerceAtLeast(1),
            zoomLevel = zoom.coerceIn(0.1f, 10f),
            offsetX = offsetX,
            offsetY = offsetY
        )

        _openedDocument.value = opened
        return opened
    }

    suspend fun savePagePosition(
        documentId: String,
        pageNumber: Int,
        zoomLevel: Float,
        offsetX: Float,
        offsetY: Float
    ) {
        documentRepository.savePagePosition(
            documentId = documentId,
            pageNumber = pageNumber,
            zoomLevel = zoomLevel,
            offsetX = offsetX,
            offsetY = offsetY,
            updatedAt = System.currentTimeMillis()
        )

        _openedDocument.update { current ->
            if (current?.documentItem.id == documentId) {
                current.copy(
                    currentPage = pageNumber,
                    zoomLevel = zoomLevel,
                    offsetX = offsetX,
                    offsetY = offsetY
                )
            } else {
                current
            }
        }
    }

    suspend fun navigateToPage(documentId: String, pageNumber: Int) {
        val current = _openedDocument.value ?: return
        if (current.documentItem.id != documentId) return

        val clampedPage = pageNumber.coerceIn(1, current.totalPages)
        documentRepository.savePagePosition(
            documentId = documentId,
            pageNumber = clampedPage,
            zoomLevel = current.zoomLevel,
            offsetX = current.offsetX,
            offsetY = current.offsetY,
            updatedAt = System.currentTimeMillis()
        )
        _openedDocument.update { it?.copy(currentPage = clampedPage) }
    }

    suspend fun updateViewTransform(
        documentId: String,
        zoomLevel: Float,
        offsetX: Float,
        offsetY: Float
    ) {
        val current = _openedDocument.value ?: return
        if (current.documentItem.id != documentId) return

        documentRepository.savePagePosition(
            documentId = documentId,
            pageNumber = current.currentPage,
            zoomLevel = zoomLevel,
            offsetX = offsetX,
            offsetY = offsetY,
            updatedAt = System.currentTimeMillis()
        )
        _openedDocument.update { it?.copy(zoomLevel = zoomLevel, offsetX = offsetX, offsetY = offsetY) }
    }

    suspend fun closeDocument() {
        _openedDocument.value = null
    }
}

package de.entencenter.tv.ui.preview

import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import de.entencenter.core.domain.usecase.OpenDocumentUseCase
import de.entencenter.core.data.model.DocumentPage
import javax.inject.Inject

@HiltViewModel
class DocumentPreviewViewModel @Inject constructor(
    private val openDocumentUseCase: OpenDocumentUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private const val ARG_DOCUMENT_ID = "document_id"

    private val documentId: String? = savedStateHandle.get<String>(ARG_DOCUMENT_ID)

    private val _uiState = MutableStateFlow(DocumentPreviewUiState(documentId = documentId))
    val uiState: StateFlow<DocumentPreviewUiState> = _uiState.asStateFlow()

    val canGoNext: Boolean
        get() = _uiState.value.currentPage < _uiState.value.totalPages

    val canGoPrevious: Boolean
        get() = _uiState.value.currentPage > 1

    val currentPage: DocumentPage?
        get() = _uiState.value.pages.firstOrNull { it.pageNumber == _uiState.value.currentPage }

    init {
        documentId?.let { viewModelScope.launch { loadDocument(it) } }
    }

    private suspend fun loadDocument(documentId: String) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        try {
            val pages = openDocumentUseCase.execute(documentId)
            val firstPage = pages.firstOrNull()
            _uiState.update {
                it.copy(
                    pages = pages,
                    currentPage = firstPage?.pageNumber ?: 1,
                    totalPages = pages.size,
                    isLoading = false,
                    error = null
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = e.message ?: "Dokument konnte nicht geöffnet werden"
                )
            }
        }
    }

    fun nextPage() {
        _uiState.update { state ->
            if (state.pages.isEmpty()) return@update state
            val nextPage = (state.currentPage + 1).coerceAtMost(state.totalPages)
            if (nextPage != state.currentPage) {
                state.copy(currentPage = nextPage, zoom = 1f)
            } else {
                state
            }
        }
    }

    fun previousPage() {
        _uiState.update { state ->
            if (state.pages.isEmpty()) return@update state
            val prevPage = (state.currentPage - 1).coerceAtLeast(1)
            if (prevPage != state.currentPage) {
                state.copy(currentPage = prevPage, zoom = 1f)
            } else {
                state
            }
        }
    }

    fun goToPage(pageNumber: Int) {
        _uiState.update { state ->
            if (state.pages.isEmpty()) return@update state
            val validPage = pageNumber.coerceIn(1, state.totalPages)
            if (validPage != state.currentPage) {
                state.copy(currentPage = validPage, zoom = 1f)
            } else {
                state
            }
        }
    }

    fun zoomIn() {
        _uiState.update { state ->
            val newZoom = (state.zoom * 1.5f).coerceAtMost(4f)
            if (newZoom != state.zoom) state.copy(zoom = newZoom) else state
        }
    }

    fun zoomOut() {
        _uiState.update { state ->
            val newZoom = (state.zoom / 1.5f).coerceAtLeast(1f)
            if (newZoom != state.zoom) state.copy(zoom = newZoom) else state
        }
    }

    fun resetZoom() {
        _uiState.update { state ->
            if (state.zoom != 1f) state.copy(zoom = 1f) else state
        }
    }

    fun retry() {
        documentId?.let { viewModelScope.launch { loadDocument(it) } }
    }

    data class DocumentPreviewUiState(
        val documentId: String? = null,
        val pages: List<DocumentPage> = emptyList(),
        val currentPage: Int = 1,
        val totalPages: Int = 0,
        val zoom: Float = 1f,
        val isLoading: Boolean = false,
        val error: String? = null
    )
}

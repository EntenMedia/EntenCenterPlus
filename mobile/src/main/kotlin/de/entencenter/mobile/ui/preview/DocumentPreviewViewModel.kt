package de.entencenter.mobile.ui.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.DocumentItem
import de.entencenter.core.data.model.DocumentPage
import de.entencenter.core.domain.usecase.LoadDocumentsUseCase
import de.entencenter.core.domain.usecase.OpenDocumentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DocumentPreviewUiState(
    val document: DocumentItem? = null,
    val pages: List<DocumentPage> = emptyList(),
    val currentPageIndex: Int = 0,
    val zoomLevel: Float = 1f,
    val minZoom: Float = 0.5f,
    val maxZoom: Float = 4.0f,
    val isAnnotationMode: Boolean = false,
    val annotations: Map<Int, List<String>> = emptyMap(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class DocumentPreviewViewModel @Inject constructor(
    private val loadDocumentsUseCase: LoadDocumentsUseCase,
    private val openDocumentUseCase: OpenDocumentUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DocumentPreviewUiState())
    val uiState: StateFlow<DocumentPreviewUiState> = _uiState.asStateFlow()

    private var currentDocumentId: String? = null

    fun loadDocument(documentId: String) {
        currentDocumentId = documentId
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            try {
                val document = loadDocumentsUseCase.getDocumentById(documentId)
                    ?: throw IllegalStateException("Dokument nicht gefunden: $documentId")

                val pages = openDocumentUseCase.openDocument(document)

                _uiState.update {
                    it.copy(
                        document = document,
                        pages = pages,
                        currentPageIndex = 0,
                        zoomLevel = 1f,
                        isLoading = false,
                        annotations = pages.indices.associate { it to emptyList<String>() }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Unbekannter Fehler beim Laden des Dokuments"
                    )
                }
            }
        }
    }

    fun nextPage() {
        _uiState.update { state ->
            val nextIndex = (state.currentPageIndex + 1).coerceAtMost(state.pages.lastIndex)
            if (nextIndex != state.currentPageIndex) {
                state.copy(currentPageIndex = nextIndex)
            } else {
                state
            }
        }
    }

    fun previousPage() {
        _uiState.update { state ->
            val prevIndex = (state.currentPageIndex - 1).coerceAtLeast(0)
            if (prevIndex != state.currentPageIndex) {
                state.copy(currentPageIndex = prevIndex)
            } else {
                state
            }
        }
    }

    fun goToPage(pageIndex: Int) {
        require(pageIndex in 0 until _uiState.value.pages.size) { "Seitenindex außerhalb des Bereichs" }
        _uiState.update { it.copy(currentPageIndex = pageIndex) }
    }

    fun zoomIn(step: Float = 0.25f) {
        _uiState.update { state ->
            val newZoom = (state.zoomLevel + step).coerceAtMost(state.maxZoom)
            if (newZoom != state.zoomLevel) {
                state.copy(zoomLevel = newZoom)
            } else {
                state
            }
        }
    }

    fun zoomOut(step: Float = 0.25f) {
        _uiState.update { state ->
            val newZoom = (state.zoomLevel - step).coerceAtLeast(state.minZoom)
            if (newZoom != state.zoomLevel) {
                state.copy(zoomLevel = newZoom)
            } else {
                state
            }
        }
    }

    fun setZoomLevel(level: Float) {
        _uiState.update { state ->
            state.copy(zoomLevel = level.coerceIn(state.minZoom, state.maxZoom))
        }
    }

    fun toggleAnnotationMode() {
        _uiState.update { state -> state.copy(isAnnotationMode = !state.isAnnotationMode) }
    }

    fun addAnnotation(pageIndex: Int, text: String) {
        require(text.isNotBlank()) { "Anmerkung darf nicht leer sein" }
        _uiState.update { state ->
            val currentAnnotations = state.annotations.toMutableMap()
            val pageAnnotations = currentAnnotations.getOrPut(pageIndex) { emptyList<String>() }.toMutableList()
            pageAnnotations.add(text)
            currentAnnotations[pageIndex] = pageAnnotations
            state.copy(annotations = currentAnnotations)
        }
    }

    fun removeAnnotation(pageIndex: Int, annotationIndex: Int) {
        _uiState.update { state ->
            val pageAnnotations = state.annotations[pageIndex] ?: return@update state
            if (annotationIndex !in pageAnnotations.indices) return@update state

            val currentAnnotations = state.annotations.toMutableMap()
            val newPageAnnotations = pageAnnotations.toMutableList()
            newPageAnnotations.removeAt(annotationIndex)
            currentAnnotations[pageIndex] = newPageAnnotations
            state.copy(annotations = currentAnnotations)
        }
    }

    fun clearAnnotations(pageIndex: Int) {
        _uiState.update { state ->
            val currentAnnotations = state.annotations.toMutableMap()
            currentAnnotations.remove(pageIndex)
            state.copy(annotations = currentAnnotations)
        }
    }

    fun clearAllAnnotations() {
        _uiState.update { state -> state.copy(annotations = emptyMap()) }
    }

    override fun onCleared() {
        super.onCleared()
        currentDocumentId = null
    }
}

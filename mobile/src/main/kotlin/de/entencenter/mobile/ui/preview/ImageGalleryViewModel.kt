package de.entencenter.mobile.ui.preview

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.GalleryFolder
import de.entencenter.core.data.model.ImageItem
import de.entencenter.core.domain.usecase.LoadGalleryImagesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.MutableStateFlow
import kotlinx.coroutines.StateFlow

data class ImageGalleryUiState(
    val images: List<ImageItem> = emptyList(),
    val folders: List<GalleryFolder> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedImageIds: Set<String> = emptySet(),
    val filterText: String = "",
    val selectedFolderId: String? = null,
    val sortBy: SortOption = SortOption.Name,
    val gridSpanCount: Int = 3,
    val isSelectionMode: Boolean = false,
    val viewMode: ViewMode = ViewMode.Grid
)

enum class SortOption {
    Name, DateNewest, DateOldest, Size
}

enum class ViewMode {
    Grid, List
}

@HiltViewModel
class ImageGalleryViewModel @Inject constructor(
    private val loadGalleryImagesUseCase: LoadGalleryImagesUseCase,
    application: Application
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ImageGalleryUiState())
    val uiState: StateFlow<ImageGalleryUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadGallery()
    }

    fun loadGallery() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val images = loadGalleryImagesUseCase()
                val state = _uiState.value
                val sorted = sortImages(images, state.sortBy)
                _uiState.update { it.copy(images = sorted, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Galerie konnte nicht geladen werden") }
            }
        }
    }

    fun refresh() {
        loadGallery()
    }

    fun setFilterText(text: String) {
        _uiState.update { it.copy(filterText = text) }
        applyFilter()
    }

    fun selectFolder(folderId: String?) {
        _uiState.update { it.copy(
            selectedFolderId = folderId,
            selectedImageIds = emptySet(),
            isSelectionMode = false
        )}
        applyFilter()
    }

    fun setSortOption(sortOption: SortOption) {
        _uiState.update { it.copy(sortBy = sortOption) }
        applyFilter()
    }

    fun setGridSpanCount(count: Int) {
        _uiState.update { it.copy(gridSpanCount = count.coerceIn(2, 6)) }
    }

    fun setViewMode(mode: ViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun toggleSelection(imageId: String) {
        val state = _uiState.value
        val newSelection = if (state.selectedImageIds.contains(imageId)) {
            state.selectedImageIds - imageId
        } else {
            state.selectedImageIds + imageId
        }
        _uiState.update { it.copy(
            selectedImageIds = newSelection,
            isSelectionMode = newSelection.isNotEmpty()
        )}
    }

    fun toggleSelectAll() {
        val state = _uiState.value
        val allIds = state.images.map { it.id }.toSet()
        val newSelection = if (state.selectedImageIds == allIds) emptySet() else allIds
        _uiState.update { it.copy(
            selectedImageIds = newSelection,
            isSelectionMode = newSelection.isNotEmpty()
        )}
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedImageIds = emptySet(), isSelectionMode = false) }
    }

    private fun applyFilter() {
        val state = _uiState.value
        var filtered = state.images.filter { image ->
            textMatches(image, state.filterText) &&
                (state.selectedFolderId == null || image.folderId == state.selectedFolderId)
        }
        filtered = sortImages(filtered, state.sortBy)
        _uiState.update { it.copy(images = filtered) }
    }

    private fun textMatches(image: ImageItem, query: String): Boolean {
        if (query.isBlank()) return true
        val lower = query.lowercase()
        return image.name.lowercase().contains(lower) ||
                image.path.lowercase().contains(lower)
    }

    private fun sortImages(images: List<ImageItem>, sortBy: SortOption): List<ImageItem> {
        return when (sortBy) {
            SortOption.Name -> images.sortedBy { it.name.lowercase() }
            SortOption.DateNewest -> images.sortedByDescending { it.dateTaken ?: it.modifiedAt ?: 0L }
            SortOption.DateOldest -> images.sortedBy { it.dateTaken ?: it.modifiedAt ?: 0L }
            SortOption.Size -> images.sortedByDescending { it.size }
        }
    }

    val selectedCount: StateFlow<Int>
        get() = _uiState.map { it.selectedImageIds.size }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )
}

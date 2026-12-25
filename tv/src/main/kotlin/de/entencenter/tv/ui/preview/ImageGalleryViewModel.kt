package de.entencenter.tv.ui.preview

import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.GalleryFolder
import de.entencenter.core.data.model.ImageItem
import de.entencenter.core.data.model.SlideshowSettings
import de.entencenter.core.domain.usecase.GenerateThumbnailResult
import de.entencenter.core.domain.usecase.GenerateThumbnailUseCase
import de.entencenter.core.domain.usecase.LoadGalleryImagesUseCase
import de.entencenter.core.domain.usecase.StartSlideshowUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ImageGalleryUiState(
    val folders: List<GalleryFolder> = emptyList(),
    val images: List<ImageItem> = emptyList(),
    val currentFolder: GalleryFolder? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedImage: ImageItem? = null,
    val isSlideshowActive: Boolean = false,
    val slideshowSettings: SlideshowSettings = SlideshowSettings(),
    val focusedImageId: String? = null,
    val thumbnailLoading: Map<String, Boolean> = emptyMap(),
    val thumbnailResults: Map<String, GenerateThumbnailResult> = emptyMap()
)

sealed class ImageGalleryEvent {
    object LoadRoot : ImageGalleryEvent()
    data class OpenFolder(val folder: GalleryFolder) : ImageGalleryEvent()
    data class SelectImage(val image: ImageItem) : ImageGalleryEvent()
    data class RequestThumbnail(val imageId: String) : ImageGalleryEvent()
    object StartSlideshow : ImageGalleryEvent()
    object StopSlideshow : ImageGalleryEvent()
    data class UpdateSlideshowSettings(val settings: SlideshowSettings) : ImageGalleryEvent()
    data class NavigateFocus(val direction: FocusDirection) : ImageGalleryEvent()
    enum class FocusDirection { UP, DOWN, LEFT, RIGHT }
    object Back : ImageGalleryEvent()
}

@HiltViewModel
class ImageGalleryViewModel @Inject constructor(
    private val loadGalleryImagesUseCase: LoadGalleryImagesUseCase,
    private val generateThumbnailUseCase: GenerateThumbnailUseCase,
    private val startSlideshowUseCase: StartSlideshowUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImageGalleryUiState())
    val uiState: StateFlow<ImageGalleryUiState> = _uiState.asStateFlow()

    private var currentFolderPath: String? = null

    init {
        loadRoot()
    }

    fun onEvent(event: ImageGalleryEvent) {
        when (event) {
            is ImageGalleryEvent.LoadRoot -> loadRoot()
            is ImageGalleryEvent.OpenFolder -> openFolder(event.folder)
            is ImageGalleryEvent.SelectImage -> selectImage(event.image)
            is ImageGalleryEvent.RequestThumbnail -> requestThumbnail(event.imageId)
            is ImageGalleryEvent.StartSlideshow -> startSlideshow()
            is ImageGalleryEvent.StopSlideshow -> stopSlideshow()
            is ImageGalleryEvent.UpdateSlideshowSettings -> updateSlideshowSettings(event.settings)
            is ImageGalleryEvent.NavigateFocus -> navigateFocus(event.direction)
            is ImageGalleryEvent.Back -> navigateBack()
        }
    }

    private fun loadRoot() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, selectedImage = null) }
            try {
                val folders = loadGalleryImagesUseCase.invoke()
                _uiState.update {
                    it.copy(
                        folders = folders,
                        images = emptyList(),
                        currentFolder = null,
                        isLoading = false,
                        focusedImageId = null
                    )
                }
                currentFolderPath = null
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Fehler beim Laden der Galerie")
                }
            }
        }
    }

    private fun openFolder(folder: GalleryFolder) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, selectedImage = null) }
            try {
                val images = loadGalleryImagesUseCase.invoke(folder.path)
                _uiState.update {
                    it.copy(
                        images = images,
                        currentFolder = folder,
                        isLoading = false,
                        focusedImageId = images.firstOrNull()?.id
                    )
                }
                currentFolderPath = folder.path
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Ordner konnte nicht geöffnet werden")
                }
            }
        }
    }

    private fun selectImage(image: ImageItem) {
        _uiState.update { it.copy(selectedImage = image, focusedImageId = image.id) }
    }

    private fun requestThumbnail(imageId: String) {
        val image = _uiState.value.images.find { it.id == imageId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(thumbnailLoading = it.thumbnailLoading + (imageId to true)) }
            try {
                val result = generateThumbnailUseCase.execute(image, 512, 512)
                _uiState.update { it.copy(thumbnailResults = it.thumbnailResults + (imageId to result)) }
            } catch (e: Exception) {
                val errorResult = GenerateThumbnailResult(
                    imageId = image.id,
                    thumbnailPath = null,
                    error = e.message ?: "Thumbnail konnte nicht erstellt werden"
                )
                _uiState.update { it.copy(thumbnailResults = it.thumbnailResults + (imageId to errorResult)) }
            } finally {
                _uiState.update { it.copy(thumbnailLoading = it.thumbnailLoading - imageId) }
            }
        }
    }

    private fun startSlideshow() {
        val images = _uiState.value.images
        if (images.isEmpty()) return
        viewModelScope.launch {
            startSlideshowUseCase.invoke(images, _uiState.value.slideshowSettings)
            _uiState.update { it.copy(isSlideshowActive = true) }
        }
    }

    private fun stopSlideshow() {
        viewModelScope.launch {
            startSlideshowUseCase.stop()
            _uiState.update { it.copy(isSlideshowActive = false) }
        }
    }

    private fun updateSlideshowSettings(settings: SlideshowSettings) {
        _uiState.update { it.copy(slideshowSettings = settings) }
    }

    private fun navigateFocus(direction: ImageGalleryEvent.FocusDirection) {
        val current = _uiState.value
        val images = current.images
        if (images.isEmpty()) return
        val currentIndex = images.indexOfFirst { it.id == current.focusedImageId }.takeIf { it >= 0 } ?: 0
        val newIndex = when (direction) {
            ImageGalleryEvent.FocusDirection.UP -> (currentIndex - 1).coerceAtLeast(0)
            ImageGalleryEvent.FocusDirection.DOWN -> (currentIndex + 1).coerceAtMost(images.lastIndex)
            ImageGalleryEvent.FocusDirection.LEFT, ImageGalleryEvent.FocusDirection.RIGHT -> currentIndex
        }
        if (newIndex != currentIndex) {
            _uiState.update { it.copy(focusedImageId = images[newIndex].id) }
        }
    }

    private fun navigateBack() {
        if (currentFolderPath == null) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val parent = loadGalleryImagesUseCase.getParentFolder(currentFolderPath!!)
                if (parent != null) {
                    openFolder(parent)
                } else {
                    loadRoot()
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Zurück nicht möglich")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    override fun onCleared() {
        super.onCleared()
        stopSlideshow()
    }
}

package de.entencenter.mobile.ui.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

data class ImageItem(
    val id: String,
    val title: String,
    val uri: String,
    val thumbnailUri: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val size: Long = 0,
    val mimeType: String = "image/jpeg",
    val dateAdded: Long = System.currentTimeMillis()
)

data class SlideshowSettings(
    val intervalSeconds: Int = 5,
    val shuffle: Boolean = false,
    val repeat: Boolean = false,
    val zoomEnabled: Boolean = true,
    val fitMode: String = "fit"
)

data class SlideshowUiState(
    val images: List<ImageItem> = emptyList(),
    val currentIndex: Int = -1,
    val currentImage: ImageItem? = null,
    val isPlaying: Boolean = false,
    val settings: SlideshowSettings = SlideshowSettings(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class SlideshowViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(SlideshowUiState())
    val uiState: StateFlow<SlideshowUiState> = _uiState.asStateFlow()

    private var slideshowJob: Job? = null

    fun setImages(images: List<ImageItem>) {
        stop()
        _uiState.update {
            it.copy(
                images = images,
                currentIndex = if (images.isNotEmpty()) 0 else -1,
                currentImage = images.firstOrNull(),
                errorMessage = null
            )
        }
    }

    fun start(settings: SlideshowSettings) {
        val images = _uiState.value.images
        if (images.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Keine Bilder für die Diashow verfügbar") }
            return
        }
        stop()
        _uiState.update {
            it.copy(
                settings = settings,
                isPlaying = true,
                currentIndex = 0,
                currentImage = images.first(),
                errorMessage = null
            )
        }

        slideshowJob = viewModelScope.launch {
            val indices = if (settings.shuffle) {
                (0 until images.size).shuffled().toList()
            } else {
                (0 until images.size).toList()
            }
            var position = 0
            while (isActive) {
                if (position >= indices.size) {
                    if (settings.repeat) {
                        position = 0
                    } else {
                        break
                    }
                }
                val index = indices[position]
                val image = images[index]
                _uiState.update {
                    it.copy(currentIndex = index, currentImage = image)
                }

                val delayMs = settings.intervalSeconds.coerceAtLeast(1) * 1000L
                delay(delayMs)
                position++
            }
            _uiState.update { it.copy(isPlaying = false) }
        }
    }

    fun pause() {
        slideshowJob?.cancel()
        slideshowJob = null
        _uiState.update { it.copy(isPlaying = false) }
    }

    fun resume() {
        val state = _uiState.value
        if (state.images.isNotEmpty() && !state.isPlaying) {
            start(state.settings)
        }
    }

    fun stop() {
        slideshowJob?.cancel()
        slideshowJob = null
        _uiState.update { it.copy(isPlaying = false, currentIndex = -1, currentImage = null) }
    }

    fun next() {
        pause()
        val images = _uiState.value.images
        if (images.isEmpty()) return
        val state = _uiState.value
        val nextIndex = (state.currentIndex + 1) % images.size
        _uiState.update {
            it.copy(currentIndex = nextIndex, currentImage = images[nextIndex])
        }
    }

    fun previous() {
        pause()
        val images = _uiState.value.images
        if (images.isEmpty()) return
        val state = _uiState.value
        val prevIndex = (state.currentIndex - 1 + images.size) % images.size
        _uiState.update {
            it.copy(currentIndex = prevIndex, currentImage = images[prevIndex])
        }
    }

    fun selectImage(index: Int) {
        pause()
        val images = _uiState.value.images
        if (index in images.indices) {
            _uiState.update {
                it.copy(currentIndex = index, currentImage = images[index])
            }
        }
    }

    fun updateSettings(settings: SlideshowSettings) {
        _uiState.update { it.copy(settings = settings) }
        if (_uiState.value.isPlaying) {
            val current = _uiState.value.currentImage
            start(settings)
            if (current != null) {
                val idx = _uiState.value.images.indexOf(current)
                if (idx >= 0) {
                    _uiState.update { it.copy(currentIndex = idx, currentImage = current) }
                }
            }
        }
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}

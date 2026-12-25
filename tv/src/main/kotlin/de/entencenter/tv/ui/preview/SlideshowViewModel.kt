package de.entencenter.tv.ui.preview

import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.ImageItem
import de.entencenter.core.data.model.SlideshowSettings
import de.entencenter.core.data.repository.CachedMediaRepository
import de.entencenter.core.data.repository.UserProfileRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SlideshowViewModel @Inject constructor(
    private val cachedMediaRepository: CachedMediaRepository,
    private val userProfileRepository: UserProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SlideshowUiState())
    val uiState: StateFlow<SlideshowUiState> = _uiState.asStateFlow()

    private val images = mutableListOf<ImageItem>()
    private var activeImages = emptyList<ImageItem>()
    private var slideshowJob: Job? = null
    private var currentIndex = -1

    fun setImages(newImages: List<ImageItem>) {
        stop()
        images.clear()
        images.addAll(newImages)
        activeImages = emptyList()
        currentIndex = if (images.isNotEmpty()) 0 else -1
        _uiState.update { state ->
            state.copy(
                images = images.toList(),
                currentImage = if (images.isNotEmpty()) images.first() else null,
                currentIndex = currentIndex,
                isPlaying = false
            )
        }
    }

    fun start(settings: SlideshowSettings) {
        if (images.isEmpty()) return
        stop()
        activeImages = if (settings.shuffle) images.shuffled() else images
        currentIndex = 0
        slideshowJob = viewModelScope.launch {
            while (isActive) {
                val image = activeImages[currentIndex]
                _uiState.update { state ->
                    state.copy(
                        settings = settings,
                        currentImage = image,
                        currentIndex = currentIndex,
                        isPlaying = true
                    )
                }
                delay(settings.intervalSeconds * 1000)
                if (!isActive) break
                currentIndex = nextIndex(currentIndex, activeImages.size, settings.repeat)
                if (currentIndex >= activeImages.size) break
            }
            _uiState.update { state -> state.copy(isPlaying = false) }
        }
    }

    private fun nextIndex(current: Int, size: Int, repeat: Boolean): Int {
        return if (repeat) (current + 1) % size else current + 1
    }

    fun pause() {
        slideshowJob?.cancel()
        slideshowJob = null
        _uiState.update { state -> state.copy(isPlaying = false) }
    }

    fun resume() {
        if (activeImages.isEmpty() || currentIndex < 0) return
        val settings = _uiState.value.settings ?: return
        slideshowJob = viewModelScope.launch {
            while (isActive) {
                val image = activeImages[currentIndex]
                _uiState.update { state ->
                    state.copy(settings = settings, currentImage = image, currentIndex = currentIndex, isPlaying = true)
                }
                delay(settings.intervalSeconds * 1000)
                if (!isActive) break
                currentIndex = nextIndex(currentIndex, activeImages.size, settings.repeat)
                if (currentIndex >= activeImages.size) break
            }
            _uiState.update { state -> state.copy(isPlaying = false) }
        }
    }

    fun stop() {
        slideshowJob?.cancel()
        slideshowJob = null
        activeImages = emptyList()
        currentIndex = -1
        _uiState.update { state ->
            state.copy(isPlaying = false, currentImage = null, currentIndex = -1, activeImages = emptyList())
        }
    }

    fun next() {
        pause()
        if (activeImages.isEmpty()) return
        currentIndex = nextIndex(currentIndex, activeImages.size, _uiState.value.settings?.repeat ?: false)
        if (currentIndex >= activeImages.size) return
        val image = activeImages[currentIndex]
        _uiState.update { state -> state.copy(currentImage = image, currentIndex = currentIndex, isPlaying = false) }
    }

    fun previous() {
        pause()
        if (activeImages.isEmpty()) return
        currentIndex = (currentIndex - 1 + activeImages.size) % activeImages.size
        val image = activeImages[currentIndex]
        _uiState.update { state -> state.copy(currentImage = image, currentIndex = currentIndex, isPlaying = false) }
    }

    fun select(index: Int) {
        pause()
        if (index < 0 || index >= activeImages.size) return
        currentIndex = index
        _uiState.update { state ->
            state.copy(currentImage = activeImages[index], currentIndex = index, isPlaying = false)
        }
    }

    fun updateSettings(settings: SlideshowSettings) {
        _uiState.update { state -> state.copy(settings = settings) }
        if (_uiState.value.isPlaying) {
            pause()
            resume()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stop()
    }

    data class SlideshowUiState(
        val images: List<ImageItem> = emptyList(),
        val activeImages: List<ImageItem> = emptyList(),
        val currentImage: ImageItem? = null,
        val currentIndex: Int = -1,
        val isPlaying: Boolean = false,
        val settings: SlideshowSettings? = null
    )
}

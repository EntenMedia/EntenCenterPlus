package de.entencenter.tv.ui.mediathek.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.Trailer
import de.entencenter.core.data.repository.ContinueWatchingRepository
import de.entencenter.core.data.repository.HiddenContentRepository
import de.entencenter.core.data.repository.MediaLibraryRepository
import de.entencenter.core.data.repository.MetadataRepository
import de.entencenter.core.data.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MediaDetailViewModel @Inject constructor(
    private val mediaLibraryRepository: MediaLibraryRepository,
    private val watchlistRepository: WatchlistRepository,
    private val hiddenContentRepository: HiddenContentRepository,
    private val continueWatchingRepository: ContinueWatchingRepository,
    private val metadataRepository: MetadataRepository
) : ViewModel() {

    data class UiState(
        val mediaItem: MediaItem? = null,
        val metadata: MediaMetadata? = null,
        val trailer: Trailer? = null,
        val isLoading: Boolean = false,
        val isWatchlisted: Boolean = false,
        val isHidden: Boolean = false,
        val isSeen: Boolean = false,
        val userRating: Double? = null,
        val continuePositionMs: Long = 0,
        val error: String? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun loadMediaItem(mediaId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val item = mediaLibraryRepository.getMediaItemById(mediaId)
                val metadata = metadataRepository.getMetadataForItem(mediaId)
                val trailer = metadataRepository.getTrailer(mediaId)
                val isWatchlisted = watchlistRepository.isWatchlisted(mediaId)
                val isHidden = hiddenContentRepository.isHidden(mediaId)

                _uiState.update { it.copy(
                    mediaItem = item,
                    metadata = metadata,
                    trailer = trailer,
                    isWatchlisted = isWatchlisted,
                    isHidden = isHidden,
                    isSeen = item.isSeen,
                    userRating = item.myRating,
                    continuePositionMs = item.playPositionMs,
                    isLoading = false
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Fehler beim Laden der Details") }
            }
        }
    }

    fun toggleWatchlist() {
        val state = _uiState.value
        val item = state.mediaItem ?: return
        viewModelScope.launch {
            try {
                if (state.isWatchlisted) {
                    watchlistRepository.removeFromWatchlist(item.id)
                } else {
                    watchlistRepository.addToWatchlist(item)
                }
                _uiState.update { it.copy(isWatchlisted = !state.isWatchlisted) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Watchlist konnte nicht aktualisiert werden") }
            }
        }
    }

    fun toggleHidden() {
        val state = _uiState.value
        val item = state.mediaItem ?: return
        viewModelScope.launch {
            try {
                if (state.isHidden) {
                    hiddenContentRepository.unhideTitle(item.id)
                } else {
                    hiddenContentRepository.hideTitle(item.id)
                }
                _uiState.update { it.copy(isHidden = !state.isHidden) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Sichtbarkeit konnte nicht geändert werden") }
            }
        }
    }

    fun markSeen(seen: Boolean) {
        val state = _uiState.value
        val item = state.mediaItem ?: return
        viewModelScope.launch {
            try {
                mediaLibraryRepository.markSeen(item.id, seen)
                _uiState.update { it.copy(isSeen = seen) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Wiedergabestatus konnte nicht aktualisiert werden") }
            }
        }
    }

    fun rateMedia(rating: Double) {
        val state = _uiState.value
        val item = state.mediaItem ?: return
        viewModelScope.launch {
            try {
                mediaLibraryRepository.rateMedia(item.id, rating)
                _uiState.update { it.copy(userRating = rating) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Bewertung konnte nicht gespeichert werden") }
            }
        }
    }

    fun updateContinueWatching(positionMs: Long, durationMs: Long) {
        val state = _uiState.value
        val item = state.mediaItem ?: return
        viewModelScope.launch {
            try {
                continueWatchingRepository.updatePosition(
                    mediaId = item.id,
                    title = item.title,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    mediaType = item.type
                )
                _uiState.update { it.copy(continuePositionMs = positionMs) }
            } catch (e: Exception) {
                // Continue-Watching-Fehler werden nicht als UI-Fehler angezeigt
            }
        }
    }

    fun refreshMetadata() {
        val state = _uiState.value
        val item = state.mediaItem ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val metadata = metadataRepository.getMetadataForItem(item.id)
                val trailer = metadataRepository.getTrailer(item.id)
                _uiState.update { it.copy(metadata = metadata, trailer = trailer, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Metadaten konnten nicht aktualisiert werden") }
            }
        }
    }
}

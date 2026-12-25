package de.entencenter.mobile.ui.mediathek.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.model.HiddenTitle
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.Trailer
import de.entencenter.core.data.model.WatchlistItem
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
    application: Application,
    private val mediaLibraryRepository: MediaLibraryRepository,
    private val metadataRepository: MetadataRepository,
    private val watchlistRepository: WatchlistRepository,
    private val hiddenContentRepository: HiddenContentRepository,
    private val continueWatchingRepository: ContinueWatchingRepository
) : AndroidViewModel(application) {

    data class MediaDetailUiState(
        val mediaItem: MediaItem? = null,
        val metadata: MediaMetadata? = null,
        val trailer: Trailer? = null,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val error: String? = null,
        val isWatchlisted: Boolean = false,
        val isHidden: Boolean = false,
        val isSeen: Boolean = false,
        val myRating: Double? = null,
        val continueWatchingEntry: ContinueWatchingEntry? = null
    )

    private val _uiState = MutableStateFlow(MediaDetailUiState())
    val uiState: StateFlow<MediaDetailUiState> = _uiState.asStateFlow()

    private var mediaItemId: String = ""
    private var nasId: String = ""

    fun loadMediaDetail(mediaItemId: String, nasId: String) {
        this.mediaItemId = mediaItemId
        this.nasId = nasId
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val item = mediaLibraryRepository.getMediaItemById(mediaItemId, nasId)
                    ?: throw IllegalStateException("Medienobjekt nicht gefunden")
                val metadata = metadataRepository.getMetadataForItem(mediaItemId, nasId)
                val trailer = metadataRepository.getTrailerForItem(mediaItemId, nasId)
                val isWatchlisted = watchlistRepository.isWatchlisted(mediaItemId, nasId)
                val isHidden = hiddenContentRepository.isHidden(mediaItemId, nasId)
                val continueEntry = continueWatchingRepository.getContinueWatchingEntry(mediaItemId, nasId)

                _uiState.value = MediaDetailUiState(
                    mediaItem = item,
                    metadata = metadata,
                    trailer = trailer,
                    isLoading = false,
                    isWatchlisted = isWatchlisted,
                    isHidden = isHidden,
                    isSeen = item.isSeen,
                    myRating = item.myRating,
                    continueWatchingEntry = continueEntry
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Unbekannter Fehler") }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, error = null) }
            try {
                val item = mediaLibraryRepository.getMediaItemById(mediaItemId, nasId)
                    ?: throw IllegalStateException("Medienobjekt nicht gefunden")
                val metadata = metadataRepository.getMetadataForItem(mediaItemId, nasId)
                val trailer = metadataRepository.getTrailerForItem(mediaItemId, nasId)
                val isWatchlisted = watchlistRepository.isWatchlisted(mediaItemId, nasId)
                val isHidden = hiddenContentRepository.isHidden(mediaItemId, nasId)
                val continueEntry = continueWatchingRepository.getContinueWatchingEntry(mediaItemId, nasId)

                _uiState.value = MediaDetailUiState(
                    mediaItem = item,
                    metadata = metadata,
                    trailer = trailer,
                    isRefreshing = false,
                    isWatchlisted = isWatchlisted,
                    isHidden = isHidden,
                    isSeen = item.isSeen,
                    myRating = item.myRating,
                    continueWatchingEntry = continueEntry
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(isRefreshing = false, error = e.message ?: "Unbekannter Fehler") }
            }
        }
    }

    fun toggleWatchlist() {
        val current = _uiState.value
        val item = current.mediaItem ?: return
        viewModelScope.launch {
            try {
                if (current.isWatchlisted) {
                    watchlistRepository.removeFromWatchlist(item.id, item.nasId ?: "")
                } else {
                    watchlistRepository.addToWatchlist(
                        WatchlistItem(
                            mediaItemId = item.id,
                            nasId = item.nasId ?: "",
                            title = item.title,
                            mediaType = item.type,
                            posterPath = item.posterPath,
                            addedAt = System.currentTimeMillis()
                        )
                    )
                }
                _uiState.update { it.copy(isWatchlisted = !current.isWatchlisted) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Watchlist konnte nicht aktualisiert werden") }
            }
        }
    }

    fun toggleHidden() {
        val current = _uiState.value
        val item = current.mediaItem ?: return
        viewModelScope.launch {
            try {
                if (current.isHidden) {
                    hiddenContentRepository.removeHiddenTitle(item.id, item.nasId ?: "")
                } else {
                    hiddenContentRepository.addHiddenTitle(
                        HiddenTitle(
                            id = item.id,
                            mediaItemId = item.id,
                            nasId = item.nasId ?: "",
                            title = item.title,
                            hiddenAt = System.currentTimeMillis()
                        )
                    )
                }
                _uiState.update { it.copy(isHidden = !current.isHidden) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Ausblenden fehlgeschlagen") }
            }
        }
    }

    fun markSeen(seen: Boolean) {
        val current = _uiState.value
        val item = current.mediaItem ?: return
        viewModelScope.launch {
            try {
                mediaLibraryRepository.markSeen(item.id, item.nasId ?: "", seen)
                _uiState.update { it.copy(
                    isSeen = seen,
                    mediaItem = current.mediaItem?.copy(isSeen = seen)
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Seen-Status konnte nicht aktualisiert werden") }
            }
        }
    }

    fun rateMedia(rating: Double) {
        val current = _uiState.value
        val item = current.mediaItem ?: return
        viewModelScope.launch {
            try {
                mediaLibraryRepository.rateMedia(item.id, item.nasId ?: "", rating)
                _uiState.update { it.copy(
                    myRating = rating,
                    mediaItem = current.mediaItem?.copy(myRating = rating, updatedAt = System.currentTimeMillis())
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Bewertung fehlgeschlagen") }
            }
        }
    }

    fun updateContinueWatching(positionMs: Long, durationMs: Long) {
        val current = _uiState.value
        val item = current.mediaItem ?: return
        viewModelScope.launch {
            try {
                continueWatchingRepository.addOrUpdateEntry(
                    ContinueWatchingEntry(
                        mediaItem = item,
                        playPositionMs = positionMs,
                        durationMs = durationMs,
                        lastPlayedAt = System.currentTimeMillis(),
                        nasId = item.nasId ?: ""
                    )
                )
                _uiState.update { it.copy(
                    mediaItem = current.mediaItem?.copy(playPositionMs = positionMs),
                    continueWatchingEntry = current.continueWatchingEntry?.copy(
                        playPositionMs = positionMs,
                        lastPlayedAt = System.currentTimeMillis()
                    )
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Fortschritt konnte nicht gespeichert werden") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

package de.entencenter.mobile.ui.mediathek.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.WatchlistItem
import de.entencenter.core.data.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchlistUiState(
    val items: List<WatchlistItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val watchlistRepository: WatchlistRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WatchlistUiState())
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    private var userId: String? = null

    fun init(userId: String) {
        this.userId = userId
        loadWatchlist()
    }

    private fun requireUserId(): String {
        return userId ?: throw IllegalStateException("userId muss über init() gesetzt werden, bevor Watchlist-Operationen ausgeführt werden.")
    }

    fun loadWatchlist() {
        val id = requireUserId()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val items: List<WatchlistItem> = watchlistRepository.getWatchlist(id).first()
                _uiState.update { it.copy(items = items, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Fehler beim Laden der Watchlist"
                    )
                }
            }
        }
    }

    fun toggleWatchlist(mediaItem: MediaItem) {
        val id = requireUserId()
        viewModelScope.launch {
            try {
                val current = _uiState.value.items
                val exists = current.any { it.mediaId == mediaItem.id }
                if (exists) {
                    watchlistRepository.removeFromWatchlist(mediaItem.id)
                    _uiState.update {
                        it.copy(items = current.filter { it.mediaId != mediaItem.id })
                    }
                } else {
                    val item = WatchlistItem(
                        id = java.util.UUID.randomUUID().toString(),
                        mediaId = mediaItem.id,
                        userId = id,
                        title = mediaItem.title,
                        posterPath = mediaItem.posterPath,
                        mediaType = mediaItem.type.name,
                        addedAt = System.currentTimeMillis()
                    )
                    watchlistRepository.addToWatchlist(item)
                    _uiState.update { it.copy(items = current + item) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        error = e.message ?: "Fehler bei der Watchlist-Änderung"
                    )
                }
            }
        }
    }

    fun removeFromWatchlist(itemId: String) {
        val id = requireUserId()
        viewModelScope.launch {
            try {
                watchlistRepository.removeFromWatchlist(itemId)
                _uiState.update {
                    it.copy(items = it.items.filter { it.id != itemId })
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        error = e.message ?: "Fehler beim Entfernen aus der Watchlist"
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

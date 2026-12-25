package de.entencenter.tv.ui.mediathek.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.WatchlistItem
import de.entencenter.core.data.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val watchlistRepository: WatchlistRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<WatchlistUiState>(WatchlistUiState.Loading)
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    private var currentUserId: String? = null
    private var watchlistJob: Job? = null

    fun loadWatchlist(userId: String) {
        currentUserId = userId
        watchlistJob?.cancel()
        _uiState.value = WatchlistUiState.Loading

        watchlistJob = viewModelScope.launch {
            watchlistRepository.getWatchlistItems(userId)
                .onEach { items ->
                    _uiState.value = WatchlistUiState.Success(items)
                }
                .catch { e ->
                    _uiState.value = WatchlistUiState.Error(e.message ?: "Unbekannter Fehler beim Laden der Watchlist")
                }
                .collect()
        }
    }

    fun addToWatchlist(item: WatchlistItem) {
        viewModelScope.launch {
            try {
                watchlistRepository.addToWatchlist(item)
            } catch (e: Exception) {
                _uiState.value = WatchlistUiState.Error(e.message ?: "Fehler beim Hinzufügen zur Watchlist")
            }
        }
    }

    fun removeFromWatchlist(itemId: String) {
        viewModelScope.launch {
            try {
                watchlistRepository.removeFromWatchlist(itemId)
            } catch (e: Exception) {
                _uiState.value = WatchlistUiState.Error(e.message ?: "Fehler beim Entfernen aus der Watchlist")
            }
        }
    }

    fun toggleWatchlist(item: WatchlistItem) {
        val currentItems = (_uiState.value as? WatchlistUiState.Success)?.items ?: emptyList()
        if (currentItems.any { it.id == item.id }) {
            removeFromWatchlist(item.id)
        } else {
            addToWatchlist(item)
        }
    }

    fun refresh() {
        currentUserId?.let { loadWatchlist(it) }
    }

    override fun onCleared() {
        watchlistJob?.cancel()
        super.onCleared()
    }
}

sealed class WatchlistUiState {
    object Loading : WatchlistUiState()
    data class Success(val items: List<WatchlistItem>) : WatchlistUiState()
    data class Error(val message: String) : WatchlistUiState()
}

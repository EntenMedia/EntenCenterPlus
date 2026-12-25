package de.entencenter.mobile.ui.livetv.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import de.entencenter.core.data.livetv.repository.LiveTvRepository
import de.entencenter.core.domain.usecase.AddCustomPlaylistUseCase
import de.entencenter.core.domain.usecase.RemoveCustomPlaylistUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class CustomPlaylistUiState(
    val playlists: List<CustomM3uPlaylist> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isRefreshing: Boolean = false,
    val refreshingPlaylistId: String? = null
)

sealed class CustomPlaylistEvent {
    object NavigateToAdd : CustomPlaylistEvent()
    data class NavigateToEdit(val playlist: CustomM3uPlaylist) : CustomPlaylistEvent()
    data class PlaylistDeleted(val playlistId: String) : CustomPlaylistEvent()
    data class PlaylistToggled(val playlistId: String, val isActive: Boolean) : CustomPlaylistEvent()
    data class PlaylistRefreshed(val playlistId: String) : CustomPlaylistEvent()
}

@HiltViewModel
class CustomPlaylistViewModel @Inject constructor(
    private val repository: LiveTvRepository,
    private val addCustomPlaylistUseCase: AddCustomPlaylistUseCase,
    private val removeCustomPlaylistUseCase: RemoveCustomPlaylistUseCase,
    application: Application
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CustomPlaylistUiState())
    val uiState: StateFlow<CustomPlaylistUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CustomPlaylistEvent>(replay = 0, extraBufferCapacity = 64)
    val events: SharedFlow<CustomPlaylistEvent> = _events.asSharedFlow()

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                isRefreshing = false,
                refreshingPlaylistId = null,
                error = throwable.message ?: "Ein unerwarteter Fehler ist aufgetreten."
            )
        }
    }

    init {
        loadPlaylists()
    }

    fun loadPlaylists() {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.getCustomPlaylists().collect { playlists ->
                _uiState.update { it.copy(playlists = playlists, isLoading = false, error = null) }
            }
        }
    }

    fun addPlaylist(
        name: String,
        url: String?,
        localFilePath: String?,
        epgUrl: String?,
        refreshIntervalMinutes: Int?
    ) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val playlist = CustomM3uPlaylist(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                url = url?.trim().takeIf { it.isNotEmpty() },
                localFilePath = localFilePath?.trim().takeIf { it.isNotEmpty() },
                epgUrl = epgUrl?.trim().takeIf { it.isNotEmpty() },
                isActive = true,
                refreshIntervalMinutes = refreshIntervalMinutes,
                lastRefreshed = null,
                entryCount = 0,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val savedPlaylist = addCustomPlaylistUseCase(playlist)
            _uiState.update {
                it.copy(
                    playlists = (it.playlists + savedPlaylist).sortedBy { it.name },
                    isLoading = false,
                    error = null
                )
            }
        }
    }

    fun updatePlaylist(playlist: CustomM3uPlaylist) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val updated = playlist.copy(updatedAt = System.currentTimeMillis())
            repository.updateCustomPlaylist(updated)
            _uiState.update {
                it.copy(
                    playlists = it.playlists.map {
                        if (it.id == updated.id) updated else it
                    }.sortedBy { it.name },
                    isLoading = false,
                    error = null
                )
            }
        }
    }

    fun removePlaylist(playlistId: String) {
        viewModelScope.launch(exceptionHandler) {
            removeCustomPlaylistUseCase(playlistId)
            _uiState.update {
                it.copy(playlists = it.playlists.filter { it.id != playlistId })
            }
            _events.emit(CustomPlaylistEvent.PlaylistDeleted(playlistId))
        }
    }

    fun togglePlaylist(playlistId: String, isActive: Boolean) {
        viewModelScope.launch(exceptionHandler) {
            repository.toggleCustomPlaylistActive(playlistId, isActive)
            _uiState.update {
                it.copy(
                    playlists = it.playlists.map {
                        if (it.id == playlistId) it.copy(isActive = isActive) else it
                    }
                )
            }
            _events.emit(CustomPlaylistEvent.PlaylistToggled(playlistId, isActive))
        }
    }

    fun refreshPlaylist(playlistId: String) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isRefreshing = true, refreshingPlaylistId = playlistId) }
            repository.refreshCustomPlaylist(playlistId)
            val now = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    refreshingPlaylistId = null,
                    playlists = it.playlists.map {
                        if (it.id == playlistId) it.copy(lastRefreshed = now) else it
                    }.sortedBy { it.name }
                )
            }
            _events.emit(CustomPlaylistEvent.PlaylistRefreshed(playlistId))
        }
    }

    fun onAddClicked() {
        _events.emit(CustomPlaylistEvent.NavigateToAdd)
    }

    fun onEditClicked(playlist: CustomM3uPlaylist) {
        _events.emit(CustomPlaylistEvent.NavigateToEdit(playlist))
    }

    fun onDeleteClicked(playlistId: String) {
        removePlaylist(playlistId)
    }

    fun onToggleClicked(playlistId: String, isActive: Boolean) {
        togglePlaylist(playlistId, isActive)
    }

    fun onRefreshClicked(playlistId: String) {
        refreshPlaylist(playlistId)
    }

    override fun onCleared() {
        super.onCleared()
    }
}

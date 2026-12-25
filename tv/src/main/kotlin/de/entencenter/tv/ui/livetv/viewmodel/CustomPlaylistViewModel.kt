package de.entencenter.tv.ui.livetv.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import de.entencenter.core.data.livetv.repository.LiveTvRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.SharingStarted
import kotlinx.coroutines.WhileSubscribed
import javax.inject.Inject

@HiltViewModel
class CustomPlaylistViewModel @Inject constructor(
    application: Application,
    private val liveTvRepository: LiveTvRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    val playlists: StateFlow<List<CustomM3uPlaylist>> = _uiState
        .map { state ->
            when (state) {
                is UiState.Success -> state.playlists
                else -> emptyList()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isAdding = MutableStateFlow(false)
    val isAdding: StateFlow<Boolean> = _isAdding.asStateFlow()

    private val _isDeleting = MutableStateFlow(false)
    val isDeleting: StateFlow<Boolean> = _isDeleting.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        loadPlaylists()
    }

    fun loadPlaylists() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val playlists = liveTvRepository.getCustomPlaylists()
                _uiState.value = UiState.Success(playlists = playlists)
            } catch (e: Exception) {
                val current = currentPlaylists()
                _uiState.value = UiState.Error(e, current)
            }
        }
    }

    fun addPlaylist(
        name: String,
        url: String?,
        filePath: String?,
        epgUrl: String?,
        refreshIntervalMinutes: Int?
    ) {
        viewModelScope.launch {
            _isAdding.value = true
            try {
                val playlist = liveTvRepository.addCustomPlaylist(
                    name = name,
                    url = url,
                    filePath = filePath,
                    epgUrl = epgUrl,
                    refreshIntervalMinutes = refreshIntervalMinutes
                )
                val current = currentPlaylists()
                _uiState.value = UiState.Success(
                    playlists = current + playlist,
                    message = "Playlist „${playlist.name}“ hinzugefügt"
                )
            } catch (e: Exception) {
                val current = currentPlaylists()
                _uiState.value = UiState.Error(e, current)
            } finally {
                _isAdding.value = false
            }
        }
    }

    fun removePlaylist(id: String) {
        viewModelScope.launch {
            _isDeleting.value = true
            try {
                liveTvRepository.removeCustomPlaylist(id)
                val current = currentPlaylists()
                _uiState.value = UiState.Success(
                    playlists = current.filter { it.id != id },
                    message = "Playlist entfernt"
                )
            } catch (e: Exception) {
                val current = currentPlaylists()
                _uiState.value = UiState.Error(e, current)
            } finally {
                _isDeleting.value = false
            }
        }
    }

    fun togglePlaylistActive(id: String) {
        viewModelScope.launch {
            try {
                val current = currentPlaylists()
                val playlist = current.find { it.id == id } ?: return@launch
                val newState = !playlist.isActive
                liveTvRepository.setCustomPlaylistActive(id, newState)
                val updated = current.map { p ->
                    if (p.id == id) p.copy(isActive = newState) else p
                }
                _uiState.value = UiState.Success(
                    playlists = updated,
                    message = if (newState) "Playlist aktiviert" else "Playlist deaktiviert"
                )
            } catch (e: Exception) {
                val current = currentPlaylists()
                _uiState.value = UiState.Error(e, current)
            }
        }
    }

    fun renamePlaylist(id: String, newName: String) {
        viewModelScope.launch {
            try {
                liveTvRepository.updateCustomPlaylistName(id, newName)
                val current = currentPlaylists()
                val updated = current.map { playlist ->
                    if (playlist.id == id) playlist.copy(name = newName) else playlist
                }
                _uiState.value = UiState.Success(
                    playlists = updated,
                    message = "Playlist umbenannt"
                )
            } catch (e: Exception) {
                val current = currentPlaylists()
                _uiState.value = UiState.Error(e, current)
            }
        }
    }

    fun refreshPlaylist(id: String) {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                liveTvRepository.refreshCustomPlaylist(id)
                loadPlaylists()
            } catch (e: Exception) {
                val current = currentPlaylists()
                _uiState.value = UiState.Error(e, current)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun reloadPlaylist(id: String) {
        refreshPlaylist(id)
    }

    fun clearMessage() {
        val current = currentPlaylists()
        _uiState.value = UiState.Success(playlists = current)
    }

    private fun currentPlaylists(): List<CustomM3uPlaylist> {
        return (_uiState.value as? UiState.Success)?.playlists ?: emptyList()
    }

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val playlists: List<CustomM3uPlaylist> = emptyList(),
            val message: String? = null
        ) : UiState()
        data class Error(
            val exception: Exception,
            val playlists: List<CustomM3uPlaylist> = emptyList()
        ) : UiState()
    }
}

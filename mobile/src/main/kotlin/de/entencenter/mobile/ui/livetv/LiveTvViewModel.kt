package de.entencenter.mobile.ui.livetv

import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import de.entencenter.core.data.livetv.repository.LiveTvRepository
import de.entencenter.core.domain.usecase.AddCustomPlaylistUseCase
import de.entencenter.core.domain.usecase.LoadChannelsUseCase
import de.entencenter.core.domain.usecase.LoadProgramUseCase
import de.entencenter.core.domain.usecase.RemoveCustomPlaylistUseCase
import de.entencenter.core.domain.usecase.ResolveStreamUseCase
import de.entencenter.core.domain.usecase.ReorderChannelsUseCase
import de.entencenter.core.domain.usecase.ToggleChannelHiddenUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LiveTvUiState(
    val channels: List<Channel> = emptyList(),
    val filteredChannels: List<Channel> = emptyList(),
    val selectedChannel: Channel? = null,
    val currentProgram: Program? = null,
    val nextProgram: Program? = null,
    val epgPrograms: List<Program> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isTablet: Boolean = false,
    val searchQuery: String = "",
    val selectedGroup: String? = null,
    val showHidden: Boolean = false,
    val sortOrder: SortOrder = SortOrder.Position,
    val customPlaylists: List<CustomM3uPlaylist> = emptyList()
)

enum class SortOrder {
    Position, Name, Group
}

sealed class LiveTvEvent {
    object LoadChannels : LiveTvEvent()
    object OpenFilterSort : LiveTvEvent()
    data class SelectChannel(val channel: Channel) : LiveTvEvent()
    data class StartPlayback(val channel: Channel, val streamInfo: StreamInfo) : LiveTvEvent()
    data class LoadProgram(val channelId: String) : LiveTvEvent()
    data class ToggleHidden(val channelId: String) : LiveTvEvent()
    data class Reorder(val channelIds: List<String>) : LiveTvEvent()
    data class SetSearchQuery(val query: String) : LiveTvEvent()
    data class SetGroup(val group: String?) : LiveTvEvent()
    data class SetShowHidden(val shown: Boolean) : LiveTvEvent()
    data class SetSortOrder(val order: SortOrder) : LiveTvEvent()
    data class ResolveStreamResult(val streamInfo: StreamInfo) : LiveTvEvent()
    data class ResolveStreamError(val message: String) : LiveTvEvent()
    data class AddCustomPlaylistResult(val playlist: CustomM3uPlaylist) : LiveTvEvent()
    data class RemoveCustomPlaylistResult(val playlistId: String) : LiveTvEvent()
    object OpenProviderLogin : LiveTvEvent()
    object OpenCustomPlaylistEditor : LiveTvEvent()
}

@HiltViewModel
class LiveTvViewModel @Inject constructor(
    private val loadChannelsUseCase: LoadChannelsUseCase,
    private val loadProgramUseCase: LoadProgramUseCase,
    private val resolveStreamUseCase: ResolveStreamUseCase,
    private val toggleChannelHiddenUseCase: ToggleChannelHiddenUseCase,
    private val reorderChannelsUseCase: ReorderChannelsUseCase,
    private val addCustomPlaylistUseCase: AddCustomPlaylistUseCase,
    private val removeCustomPlaylistUseCase: RemoveCustomPlaylistUseCase,
    private val liveTvRepository: LiveTvRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LiveTvUiState())
    val uiState: StateFlow<LiveTvUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<LiveTvEvent>(replay = 0, extraBufferCapacity = 64)
    val events: SharedFlow<LiveTvEvent> = _events.asSharedFlow()

    init {
        loadChannels()
        loadCustomPlaylists()
    }

    fun loadChannels() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val channels = loadChannelsUseCase.invoke(providerId = null, includeHidden = _uiState.value.showHidden)
                _uiState.update { it.copy(
                    channels = channels,
                    filteredChannels = filterAndSort(channels),
                    isLoading = false
                ) }
                _events.emit(LiveTvEvent.LoadChannels)
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = e.message ?: "Fehler beim Laden der Kanäle"
                ) }
            }
        }
    }

    fun loadCustomPlaylists() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val playlists = liveTvRepository.getCustomPlaylists()
                _uiState.update { it.copy(
                    customPlaylists = playlists,
                    isLoading = false
                ) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = e.message ?: "Fehler beim Laden der Playlisten"
                ) }
            }
        }
    }

    fun selectChannel(channel: Channel) {
        _uiState.update { it.copy(selectedChannel = channel) }
        loadProgram(channel.id)
        _events.emit(LiveTvEvent.SelectChannel(channel))
    }

    fun onChannelClicked(channel: Channel) {
        selectChannel(channel)
    }

    fun startPlayback(channel: Channel) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val streamInfo = resolveStreamUseCase.invoke(channel.id)
                _events.emit(LiveTvEvent.StartPlayback(channel, streamInfo))
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = e.message ?: "Fehler beim Auflösen des Streams"
                ) }
                _events.emit(LiveTvEvent.ResolveStreamError(e.message ?: "Unbekannter Fehler"))
            }
        }
    }

    fun loadProgram(channelId: String) {
        viewModelScope.launch {
            try {
                val programs = loadProgramUseCase.invoke(channelId)
                val now = System.currentTimeMillis()
                val current = programs.firstOrNull { it.startTime <= now && it.endTime > now }
                val next = programs.firstOrNull { it.startTime > now }
                _uiState.update { it.copy(
                    currentProgram = current,
                    nextProgram = next,
                    epgPrograms = programs
                ) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Fehler beim Laden des EPG"
                ) }
            }
        }
    }

    fun toggleHidden(channelId: String) {
        viewModelScope.launch {
            try {
                val current = _uiState.value.channels.firstOrNull { it.id == channelId }
                val newHidden = current?.isHidden == false
                toggleChannelHiddenUseCase.invoke(channelId, newHidden)
                val updated = _uiState.value.channels.map { c ->
                    if (c.id == channelId) c.copy(isHidden = newHidden) else c
                }
                _uiState.update { it.copy(
                    channels = updated,
                    filteredChannels = filterAndSort(updated)
                ) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Fehler beim Ändern der Sichtbarkeit"
                ) }
            }
        }
    }

    fun toggleHidden(channel: Channel) {
        toggleHidden(channel.id)
    }

    fun reorderChannels(channelIds: List<String>) {
        viewModelScope.launch {
            try {
                reorderChannelsUseCase.invoke(channelIds)
                val idMap = _uiState.value.channels.associateBy { it.id }
                val ordered = channelIds.mapNotNull { idMap[it] }
                _uiState.update { it.copy(
                    channels = ordered,
                    filteredChannels = filterAndSort(ordered)
                ) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Fehler beim Sortieren der Kanäle"
                ) }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        _uiState.update { it.copy(filteredChannels = filterAndSort(_uiState.value.channels)) }
    }

    fun onQueryChanged(query: String) {
        setSearchQuery(query)
    }

    fun search(query: String) {
        onQueryChanged(query)
    }

    fun setGroup(group: String?) {
        _uiState.update { it.copy(selectedGroup = group) }
        _uiState.update { it.copy(filteredChannels = filterAndSort(_uiState.value.channels)) }
    }

    fun setShowHidden(shown: Boolean) {
        _uiState.update { it.copy(showHidden = shown) }
        _uiState.update { it.copy(filteredChannels = filterAndSort(_uiState.value.channels)) }
    }

    fun setSortOrder(order: SortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
        _uiState.update { it.copy(filteredChannels = filterAndSort(_uiState.value.channels)) }
    }

    fun openFilterSort() {
        _events.emit(LiveTvEvent.OpenFilterSort)
    }

    fun setTablet(isTablet: Boolean) {
        _uiState.update { it.copy(isTablet = isTablet) }
    }

    fun addCustomPlaylist(name: String, url: String?, filePath: String?) {
        viewModelScope.launch {
            try {
                addCustomPlaylistUseCase.invoke(name, url, filePath)
                loadCustomPlaylists()
                _events.emit(LiveTvEvent.OpenCustomPlaylistEditor)
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Fehler beim Hinzufügen der Playlist"
                ) }
            }
        }
    }

    fun removeCustomPlaylist(playlistId: String) {
        viewModelScope.launch {
            try {
                removeCustomPlaylistUseCase.invoke(playlistId)
                loadCustomPlaylists()
                _events.emit(LiveTvEvent.RemoveCustomPlaylistResult(playlistId))
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Fehler beim Entfernen der Playlist"
                ) }
            }
        }
    }

    private fun filterAndSort(channels: List<Channel>): List<Channel> {
        val state = _uiState.value
        var filtered = channels
        if (!state.showHidden) {
            filtered = filtered.filter { !it.isHidden }
        }
        state.selectedGroup?.let { group ->
            filtered = filtered.filter { it.group == group }
        }
        state.searchQuery.takeIf { it.isNotEmpty() }?.let { query ->
            filtered = filtered.filter { it.name.contains(query, ignoreCase = true) }
        }
        return when (state.sortOrder) {
            SortOrder.Name -> filtered.sortedBy { it.name }
            SortOrder.Group -> filtered.sortedBy { it.group ?: "" }.thenBy { it.name }
            SortOrder.Position -> filtered.sortedBy { it.position }
        }
    }
}

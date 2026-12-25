package de.entencenter.tv.ui.livetv

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.model.StreamInfo
import de.entencenter.core.domain.usecase.AddCustomPlaylistUseCase
import de.entencenter.core.domain.usecase.LoadChannelsUseCase
import de.entencenter.core.domain.usecase.LoadProgramUseCase
import de.entencenter.core.domain.usecase.RemoveCustomPlaylistUseCase
import de.entencenter.core.domain.usecase.ResolveStreamUseCase
import de.entencenter.core.domain.usecase.ReorderChannelsUseCase
import de.entencenter.core.domain.usecase.ToggleChannelHiddenUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

data class LiveTvUiState(
    val channels: List<Channel> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedChannel: Channel? = null,
    val currentProgram: Program? = null,
    val resolvedStream: StreamInfo? = null,
    val isEpgOverlayVisible: Boolean = false,
    val isReorderMode: Boolean = false
)

@HiltViewModel
class LiveTvViewModel @Inject constructor(
    application: Application,
    private val loadChannelsUseCase: LoadChannelsUseCase,
    private val loadProgramUseCase: LoadProgramUseCase,
    private val resolveStreamUseCase: ResolveStreamUseCase,
    private val toggleChannelHiddenUseCase: ToggleChannelHiddenUseCase,
    private val reorderChannelsUseCase: ReorderChannelsUseCase,
    private val addCustomPlaylistUseCase: AddCustomPlaylistUseCase,
    private val removeCustomPlaylistUseCase: RemoveCustomPlaylistUseCase
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(LiveTvUiState())
    val uiState: StateFlow<LiveTvUiState> = _uiState.asStateFlow()

    init {
        loadChannels()
    }

    fun loadChannels() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val channels = loadChannelsUseCase.execute()
                _uiState.update { it.copy(channels = channels, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Fehler beim Laden der Senderliste"
                    )
                }
            }
        }
    }

    fun selectChannel(channel: Channel) {
        _uiState.update { it.copy(selectedChannel = channel, isEpgOverlayVisible = true) }
        loadProgram(channel.id)
    }

    private fun loadProgram(channelId: String) {
        viewModelScope.launch {
            try {
                val program = loadProgramUseCase.execute(channelId)
                _uiState.update { it.copy(currentProgram = program) }
            } catch (e: Exception) {
                _uiState.update { it.copy(currentProgram = null) }
            }
        }
    }

    fun resolveStream(channelId: String) {
        viewModelScope.launch {
            try {
                val streamInfo = resolveStreamUseCase.execute(channelId)
                _uiState.update { it.copy(resolvedStream = streamInfo) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        error = e.message ?: "Fehler beim Auflösen des Stream",
                        resolvedStream = null
                    )
                }
            }
        }
    }

    fun toggleChannelHidden(channel: Channel) {
        viewModelScope.launch {
            try {
                toggleChannelHiddenUseCase.execute(channel.id, !channel.isHidden)
                loadChannels()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Ändern der Sender-Sichtbarkeit")
                }
            }
        }
    }

    fun reorderChannels(orderedChannelIds: List<String>) {
        viewModelScope.launch {
            try {
                reorderChannelsUseCase.execute(orderedChannelIds)
                loadChannels()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Sortieren der Sender")
                }
            }
        }
    }

    fun toggleEpgOverlay(visible: Boolean) {
        _uiState.update { it.copy(isEpgOverlayVisible = visible) }
    }

    fun toggleReorderMode() {
        _uiState.update { it.copy(isReorderMode = !it.isReorderMode) }
    }

    fun addCustomPlaylist(name: String, url: String?) {
        viewModelScope.launch {
            try {
                addCustomPlaylistUseCase.execute(name, url)
                loadChannels()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Hinzufügen der Playlist")
                }
            }
        }
    }

    fun removeCustomPlaylist(playlistId: String) {
        viewModelScope.launch {
            try {
                removeCustomPlaylistUseCase.execute(playlistId)
                loadChannels()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Entfernen der Playlist")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearResolvedStream() {
        _uiState.update { it.copy(resolvedStream = null) }
    }
}

package de.entencenter.tv.ui.livetv.viewmodel

import android.app.Application
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.domain.usecase.LoadChannelsUseCase
import de.entencenter.core.domain.usecase.ReorderChannelsUseCase
import de.entencenter.core.domain.usecase.ToggleChannelHiddenUseCase
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ChannelViewModel @Inject constructor(
    application: Application,
    private val loadChannelsUseCase: LoadChannelsUseCase,
    private val toggleChannelHiddenUseCase: ToggleChannelHiddenUseCase,
    private val reorderChannelsUseCase: ReorderChannelsUseCase
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ChannelUiState())
    val uiState: StateFlow<ChannelUiState> = _uiState.asStateFlow()

    private var currentProviderId: String? = null
    private var currentGroup: String? = null
    private var currentIncludeHidden = false

    fun loadChannels(
        providerId: String? = null,
        group: String? = null,
        includeHidden: Boolean = false
    ) {
        currentProviderId = providerId
        currentGroup = group
        currentIncludeHidden = includeHidden

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val channels = loadChannelsUseCase.execute(providerId, group, includeHidden)
                _uiState.update {
                    it.copy(
                        channels = channels,
                        isLoading = false,
                        error = null,
                        searchQuery = null
                    )
                }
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

    fun refresh() {
        loadChannels(currentProviderId, currentGroup, currentIncludeHidden)
    }

    fun toggleHidden(channel: Channel) {
        viewModelScope.launch {
            try {
                toggleChannelHiddenUseCase.execute(channel.id, !channel.isHidden)
                val updatedChannels = _uiState.value.channels.map { c ->
                    if (c.id == channel.id) c.copy(isHidden = !c.isHidden) else c
                }
                _uiState.update { it.copy(channels = updatedChannels) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Ändern der Sichtbarkeit")
                }
            }
        }
    }

    fun startReorderMode() {
        _uiState.update { it.copy(reorderMode = true, selectedChannelId = null) }
    }

    fun exitReorderMode() {
        _uiState.update { it.copy(reorderMode = false, selectedChannelId = null) }
    }

    fun selectChannelForReorder(channelId: String) {
        _uiState.update { it.copy(selectedChannelId = channelId) }
    }

    fun moveChannelUp() {
        val selectedId = _uiState.value.selectedChannelId ?: return
        val channels = _uiState.value.channels.toMutableList()
        val currentIndex = channels.indexOfFirst { it.id == selectedId }
        if (currentIndex <= 0) return
        channels.swap(currentIndex - 1, currentIndex)
        _uiState.update {
            it.copy(
                channels = channels,
                selectedChannelId = selectedId
            )
        }
    }

    fun moveChannelDown() {
        val selectedId = _uiState.value.selectedChannelId ?: return
        val channels = _uiState.value.channels.toMutableList()
        val currentIndex = channels.indexOfFirst { it.id == selectedId }
        if (currentIndex < 0 || currentIndex >= channels.size - 1) return
        channels.swap(currentIndex, currentIndex + 1)
        _uiState.update {
            it.copy(
                channels = channels,
                selectedChannelId = selectedId
            )
        }
    }

    fun confirmReorder() {
        val providerId = currentProviderId ?: return
        val selectedId = _uiState.value.selectedChannelId
        val orderedIds = _uiState.value.channels.map { it.id }

        viewModelScope.launch {
            try {
                reorderChannelsUseCase.execute(providerId, orderedIds)
                exitReorderMode()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Speichern der Senderreihenfolge")
                }
            }
        }
    }

    fun filterByGroup(group: String?) {
        loadChannels(currentProviderId, group, currentIncludeHidden)
    }

    fun setShowHidden(showHidden: Boolean) {
        loadChannels(currentProviderId, currentGroup, showHidden)
    }

    fun search(query: String) {
        val allChannels = _uiState.value.channels
        val filtered = if (query.isBlank()) allChannels else allChannels.filter {
            it.name.contains(query, ignoreCase = true)
        }
        _uiState.update { it.copy(channels = filtered, searchQuery = query.takeIf { it.isNotBlank() }) }
    }

    data class ChannelUiState(
        val channels: List<Channel> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null,
        val reorderMode: Boolean = false,
        val selectedChannelId: String? = null,
        val searchQuery: String? = null
    )
}

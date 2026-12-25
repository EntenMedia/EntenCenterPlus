package de.entencenter.mobile.ui.livetv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.StateFlow
import androidx.lifecycle.MutableStateFlow
import androidx.lifecycle.asStateFlow
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.domain.usecase.LoadChannelsUseCase
import de.entencenter.core.domain.usecase.ReorderChannelsUseCase
import de.entencenter.core.domain.usecase.ToggleChannelHiddenUseCase
import kotlinx.coroutines.launch

data class ChannelUiState(
    val channels: List<Channel> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedProviderId: String? = null,
    val showHidden: Boolean = false,
    val sortOrder: ChannelSortOrder = ChannelSortOrder.Position,
    val isReorderMode: Boolean = false,
    val draggedChannelId: String? = null
)

enum class ChannelSortOrder {
    Position,
    Name,
    Group,
    Provider
}

class ChannelViewModel(
    private val loadChannelsUseCase: LoadChannelsUseCase,
    private val reorderChannelsUseCase: ReorderChannelsUseCase,
    private val toggleChannelHiddenUseCase: ToggleChannelHiddenUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChannelUiState())
    val uiState: StateFlow<ChannelUiState> = _uiState.asStateFlow()

    init {
        loadChannels()
    }

    fun loadChannels() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val current = _uiState.value
                val channels = loadChannelsUseCase.invoke(
                    providerId = current.selectedProviderId,
                    includeHidden = current.showHidden
                )
                val sorted = sortChannels(channels, current.sortOrder)
                _uiState.value = _uiState.value.copy(channels = sorted, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Fehler beim Laden der Senderliste"
                )
            }
        }
    }

    fun setProviderFilter(providerId: String?) {
        _uiState.value = _uiState.value.copy(selectedProviderId = providerId)
        loadChannels()
    }

    fun toggleShowHidden() {
        _uiState.value = _uiState.value.copy(showHidden = !_uiState.value.showHidden)
        loadChannels()
    }

    fun setSortOrder(sortOrder: ChannelSortOrder) {
        _uiState.value = _uiState.value.copy(sortOrder = sortOrder)
        val current = _uiState.value
        val sorted = sortChannels(current.channels, sortOrder)
        _uiState.value = _uiState.value.copy(channels = sorted)
    }

    fun toggleChannelHidden(channelId: String) {
        viewModelScope.launch {
            try {
                val channel = _uiState.value.channels.firstOrNull { it.id == channelId } ?: return@launch
                toggleChannelHiddenUseCase.invoke(channelId, !channel.isHidden)
                loadChannels()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Fehler beim Ändern der Sender-Sichtbarkeit"
                )
            }
        }
    }

    fun setReorderMode(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            isReorderMode = enabled,
            draggedChannelId = null
        )
    }

    fun startDrag(channelId: String) {
        _uiState.value = _uiState.value.copy(draggedChannelId = channelId)
    }

    fun endDrag() {
        _uiState.value = _uiState.value.copy(draggedChannelId = null)
    }

    fun onChannelMoved(fromPosition: Int, toPosition: Int) {
        val current = _uiState.value
        if (!current.isReorderMode || fromPosition == toPosition) return

        val channels = current.channels.toMutableList()
        if (fromPosition < 0 || fromPosition >= channels.size || toPosition < 0 || toPosition >= channels.size) return

        val moved = channels.removeAt(fromPosition)
        channels.add(toPosition, moved)

        val reordered = channels.mapIndexed { index, channel ->
            channel.copy(position = index)
        }

        _uiState.value = _uiState.value.copy(
            channels = reordered,
            draggedChannelId = null
        )

        viewModelScope.launch {
            try {
                reorderChannelsUseCase.invoke(reordered.map { it.id })
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Fehler beim Speichern der neuen Reihenfolge"
                )
                loadChannels()
            }
        }
    }

    private fun sortChannels(channels: List<Channel>, order: ChannelSortOrder): List<Channel> {
        return when (order) {
            ChannelSortOrder.Position -> channels.sortedBy { it.position }
            ChannelSortOrder.Name -> channels.sortedBy { it.name.lowercase() }
            ChannelSortOrder.Group -> channels.sortedBy { (it.group ?: "").lowercase() }.thenBy { it.name.lowercase() }
            ChannelSortOrder.Provider -> channels.sortedBy { it.providerId }.thenBy { it.position }
        }
    }
}

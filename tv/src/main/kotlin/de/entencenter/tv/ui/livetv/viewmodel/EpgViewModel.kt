package de.entencenter.tv.ui.livetv.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.repository.EpgRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import javax.inject.Inject

class EpgViewModel @Inject constructor(
    application: Application,
    private val epgRepository: EpgRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EpgUiState())
    val uiState: StateFlow<EpgUiState> = _uiState.asStateFlow()

    private val selectedChannelId = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            selectedChannelId
                .distinctUntilChanged()
                .flatMapLatest { channelId ->
                    if (channelId.isNullOrBlank()) {
                        flow { emit(emptyList<Program>()) }
                    } else {
                        epgRepository.getProgramsForChannel(channelId)
                    }
                }
                .collect { programs ->
                    _uiState.update { state ->
                        state.copy(programs = programs, loading = false, error = null)
                    }
                }
        }
    }

    fun selectChannel(channel: Channel) {
        selectedChannelId.value = channel.id
        _uiState.update { state ->
            state.copy(
                selectedChannel = channel,
                programs = emptyList(),
                loading = true,
                error = null
            )
        }
    }

    fun refreshEpg(channelId: String) {
        viewModelScope.launch {
            _uiState.update { state -> state.copy(loading = true, error = null) }
            try {
                epgRepository.refreshEpg(channelId)
                _uiState.update { state -> state.copy(loading = false) }
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        error = e.message ?: "EPG-Aktualisierung fehlgeschlagen",
                        loading = false
                    )
                }
            }
        }
    }

    data class EpgUiState(
        val selectedChannel: Channel? = null,
        val currentProgram: Program? = null,
        val programs: List<Program> = emptyList(),
        val loading: Boolean = false,
        val error: String? = null
    )
}

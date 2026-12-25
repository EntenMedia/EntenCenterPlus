package de.entencenter.mobile.ui.livetv.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.livetv.repository.EpgRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class EpgViewModel @Inject constructor(
    application: Application,
    private val epgRepository: EpgRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EpgUiState())
    val uiState: StateFlow<EpgUiState> = _uiState.asStateFlow()

    private val programFlows = mutableMapOf<String, StateFlow<List<Program>>>()
    private val locks = mutableMapOf<String, Any>()

    fun observePrograms(channelId: String): StateFlow<List<Program>> {
        synchronized(this) {
            val lock = locks.getOrPut(channelId) { Any() }
            synchronized(lock) {
                return programFlows.getOrPut(channelId) {
                    epgRepository.observePrograms(channelId)
                        .stateIn(
                            scope = viewModelScope,
                            started = SharingStarted.WhileSubscribed(5_000),
                            initialValue = emptyList()
                        )
                }
            }
        }
    }

    fun loadPrograms(channelId: String) {
        observePrograms(channelId)
    }

    suspend fun refreshPrograms(channelId: String) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        try {
            epgRepository.refreshPrograms(channelId)
            _uiState.update { it.copy(isLoading = false, lastUpdated = System.currentTimeMillis()) }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = e.message ?: "EPG konnte nicht aktualisiert werden"
                )
            }
        }
    }

    fun currentProgram(programs: List<Program>): Program? {
        val now = System.currentTimeMillis()
        return programs.firstOrNull { program ->
            program.startTime <= now && program.endTime > now
        }
    }

    fun upcomingPrograms(programs: List<Program>, limit: Int = 5): List<Program> {
        val now = System.currentTimeMillis()
        return programs
            .filter { it.startTime > now }
            .sortedBy { it.startTime }
            .take(limit)
    }

    fun programProgress(program: Program): Float {
        val now = System.currentTimeMillis()
        val duration = program.endTime - program.startTime
        if (duration <= 0) return 0f
        val elapsed = now - program.startTime
        return (elapsed.coerceIn(0, duration) / duration.toFloat())
    }

    fun clearChannel(channelId: String) {
        synchronized(this) {
            programFlows.remove(channelId)
            locks.remove(channelId)
        }
    }

    override fun onCleared() {
        super.onCleared()
        synchronized(this) {
            programFlows.clear()
            locks.clear()
        }
    }

    data class EpgUiState(
        val isLoading: Boolean = false,
        val error: String? = null,
        val lastUpdated: Long = 0
    )
}

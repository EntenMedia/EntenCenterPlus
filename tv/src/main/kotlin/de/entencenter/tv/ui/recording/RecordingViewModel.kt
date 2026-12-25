package de.entencenter.tv.ui.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class Recording(
    val id: String,
    val title: String,
    val description: String?,
    val channel: String?,
    val startTime: Long,
    val endTime: Long,
    val status: RecordingStatus,
    val filePath: String?,
    val durationSeconds: Long,
    val createdAt: Long
)

enum class RecordingStatus {
    SCHEDULED, RECORDING, COMPLETED, FAILED, STOPPED
}

data class RecordingQuota(
    val totalSpaceBytes: Long,
    val usedSpaceBytes: Long,
    val availableSpaceBytes: Long,
    val maxRecordings: Int,
    val currentRecordingCount: Int
)

data class RecordingSchedule(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val channel: String,
    val startTime: Long,
    val endTime: Long,
    val repeatDaily: Boolean = false,
    val repeatWeekly: Boolean = false
)

interface RecordingRepository {
    suspend fun getRecordings(): List<Recording>
    suspend fun getQuota(): RecordingQuota
    suspend fun startRecording(schedule: RecordingSchedule): String
    suspend fun stopRecording(recordingId: String)
    suspend fun deleteRecording(recordingId: String)
}

class DefaultRecordingRepository : RecordingRepository {
    private val recordings = mutableListOf<Recording>()
    private val quota = RecordingQuota(
        totalSpaceBytes = 2_000_000_000_000L,
        usedSpaceBytes = 0L,
        availableSpaceBytes = 2_000_000_000_000L,
        maxRecordings = 50,
        currentRecordingCount = 0
    )

    override suspend fun getRecordings(): List<Recording> = recordings.toList()

    override suspend fun getQuota(): RecordingQuota = quota

    override suspend fun startRecording(schedule: RecordingSchedule): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        recordings.add(
            Recording(
                id = id,
                title = schedule.title,
                description = null,
                channel = schedule.channel,
                startTime = schedule.startTime,
                endTime = schedule.endTime,
                status = RecordingStatus.RECORDING,
                filePath = null,
                durationSeconds = 0,
                createdAt = now
            )
        )
        return id
    }

    override suspend fun stopRecording(recordingId: String) {
        val index = recordings.indexOfFirst { it.id == recordingId }
        if (index >= 0) {
            recordings[index] = recordings[index].copy(status = RecordingStatus.STOPPED)
        }
    }

    override suspend fun deleteRecording(recordingId: String) {
        recordings.removeAll { it.id == recordingId }
    }
}

class RecordingViewModel(
    private val recordingRepository: RecordingRepository = DefaultRecordingRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        loadRecordings()
    }

    fun loadRecordings() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null, message = null)
            try {
                val recordings = recordingRepository.getRecordings()
                val quota = recordingRepository.getQuota()
                _uiState.value = _uiState.value.copy(
                    recordings = recordings,
                    quota = quota,
                    loading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = e.message ?: "Aufnahmen konnten nicht geladen werden"
                )
            }
        }
    }

    fun startRecording(schedule: RecordingSchedule) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null, message = null)
            try {
                val recordingId = recordingRepository.startRecording(schedule)
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    message = "Aufnahme wurde gestartet ($recordingId)"
                )
                loadRecordings()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = e.message ?: "Aufnahme konnte nicht gestartet werden"
                )
            }
        }
    }

    fun stopRecording(recordingId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(error = null, message = null)
            try {
                recordingRepository.stopRecording(recordingId)
                _uiState.value = _uiState.value.copy(message = "Aufnahme wurde gestoppt")
                loadRecordings()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Aufnahme konnte nicht gestoppt werden"
                )
            }
        }
    }

    fun deleteRecording(recordingId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null, message = null)
            try {
                recordingRepository.deleteRecording(recordingId)
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    message = "Aufnahme wurde gelöscht"
                )
                loadRecordings()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = e.message ?: "Aufnahme konnte nicht gelöscht werden"
                )
            }
        }
    }

    fun refresh() {
        loadRecordings()
    }

    data class UiState(
        val recordings: List<Recording> = emptyList(),
        val quota: RecordingQuota? = null,
        val loading: Boolean = false,
        val error: String? = null,
        val message: String? = null
    )
}

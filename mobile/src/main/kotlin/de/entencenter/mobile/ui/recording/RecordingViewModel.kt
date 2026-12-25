package de.entencenter.mobile.ui.recording

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.repository.RecordingRepository
import de.entencenter.core.data.model.recording.Recording
import de.entencenter.core.data.model.recording.RecordingSchedule
import de.entencenter.core.data.model.recording.QuotaInfo
import de.entencenter.core.data.model.recording.RecordingStatus
import de.entencenter.core.data.model.recording.RecordingQuality
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

@HiltViewModel
class RecordingViewModel @Inject constructor(
    private val recordingRepository: RecordingRepository,
    application: Application
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(RecordingUiState())
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    private val _recordings = MutableStateFlow(emptyList<Recording>())
    val recordings: StateFlow<List<Recording>> = _recordings.asStateFlow()

    private val _schedules = MutableStateFlow(emptyList<RecordingSchedule>())
    val schedules: StateFlow<List<RecordingSchedule>> = _schedules.asStateFlow()

    private val _quota = MutableStateFlow<QuotaInfo?>(null)
    val quota: StateFlow<QuotaInfo?> = _quota.asStateFlow()

    private val _retentionDays = MutableStateFlow<Int?>(null)
    val retentionDays: StateFlow<Int?> = _retentionDays.asStateFlow()

    private val _defaultQuality = MutableStateFlow<RecordingQuality?>(null)
    val defaultQuality: StateFlow<RecordingQuality?> = _defaultQuality.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                supervisorScope {
                    launch { loadRecordingsInternal() }
                    launch { loadSchedulesInternal() }
                    launch { loadQuotaInternal() }
                    launch { loadRetentionSettingsInternal() }
                    launch { loadDefaultQualityInternal() }
                }
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Fehler beim Laden der Aufnahmen"
                refreshUiState()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadRecordings() {
        viewModelScope.launch {
            _error.value = null
            try {
                loadRecordingsInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Aufnahmen konnten nicht geladen werden"
                refreshUiState()
            }
        }
    }

    private suspend fun loadRecordingsInternal() {
        val list = recordingRepository.getRecordings()
        _recordings.value = list
    }

    fun loadSchedules() {
        viewModelScope.launch {
            _error.value = null
            try {
                loadSchedulesInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Aufnahmezeitpläne konnten nicht geladen werden"
                refreshUiState()
            }
        }
    }

    private suspend fun loadSchedulesInternal() {
        val list = recordingRepository.getSchedules()
        _schedules.value = list
    }

    fun loadQuota() {
        viewModelScope.launch {
            _error.value = null
            try {
                loadQuotaInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Kontingent konnte nicht geladen werden"
                refreshUiState()
            }
        }
    }

    private suspend fun loadQuotaInternal() {
        val info = recordingRepository.getQuotaInfo()
        _quota.value = info
    }

    fun loadRetentionSettings() {
        viewModelScope.launch {
            _error.value = null
            try {
                loadRetentionSettingsInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Aufbewahrungsdauer konnte nicht geladen werden"
                refreshUiState()
            }
        }
    }

    private suspend fun loadRetentionSettingsInternal() {
        val days = recordingRepository.getRetentionDays()
        _retentionDays.value = days
    }

    fun loadDefaultQuality() {
        viewModelScope.launch {
            _error.value = null
            try {
                loadDefaultQualityInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Standardqualität konnte nicht geladen werden"
                refreshUiState()
            }
        }
    }

    private suspend fun loadDefaultQualityInternal() {
        val quality = recordingRepository.getDefaultQuality()
        _defaultQuality.value = quality
    }

    fun scheduleRecording(schedule: RecordingSchedule) {
        viewModelScope.launch {
            _error.value = null
            try {
                recordingRepository.scheduleRecording(schedule)
                loadSchedulesInternal()
                loadQuotaInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Aufnahme konnte nicht geplant werden"
                refreshUiState()
            }
        }
    }

    fun cancelSchedule(scheduleId: String) {
        viewModelScope.launch {
            _error.value = null
            try {
                recordingRepository.cancelSchedule(scheduleId)
                loadSchedulesInternal()
                loadQuotaInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Aufnahme konnte nicht storniert werden"
                refreshUiState()
            }
        }
    }

    fun deleteRecording(recordingId: String) {
        viewModelScope.launch {
            _error.value = null
            try {
                recordingRepository.deleteRecording(recordingId)
                loadRecordingsInternal()
                loadQuotaInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Aufnahme konnte nicht gelöscht werden"
                refreshUiState()
            }
        }
    }

    fun retryRecording(recordingId: String) {
        viewModelScope.launch {
            _error.value = null
            try {
                recordingRepository.retryRecording(recordingId)
                loadRecordingsInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Wiederholung der Aufnahme fehlgeschlagen"
                refreshUiState()
            }
        }
    }

    fun updateRetentionDays(days: Int) {
        viewModelScope.launch {
            _error.value = null
            try {
                recordingRepository.setRetentionDays(days)
                loadRetentionSettingsInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Aufbewahrungsdauer konnte nicht gespeichert werden"
                refreshUiState()
            }
        }
    }

    fun setDefaultQuality(quality: RecordingQuality) {
        viewModelScope.launch {
            _error.value = null
            try {
                recordingRepository.setDefaultQuality(quality)
                loadDefaultQualityInternal()
                refreshUiState()
            } catch (e: Exception) {
                _error.value = e.message ?: "Standardqualität konnte nicht gespeichert werden"
                refreshUiState()
            }
        }
    }

    fun getRecordingsByStatus(status: RecordingStatus): List<Recording> {
        return _recordings.value.filter { it.status == status }
    }

    fun getUpcomingSchedules(): List<RecordingSchedule> {
        val now = System.currentTimeMillis()
        return _schedules.value.filter { it.startTimeMillis > now }
    }

    fun getAvailableStoragePercent(): Float {
        val quota = _quota.value ?: return 0f
        return if (quota.totalQuotaBytes > 0) (quota.usedBytes.toFloat() / quota.totalQuotaBytes) * 100f else 0f
    }

    fun canScheduleMore(): Boolean {
        val quota = _quota.value ?: return false
        return quota.usedBytes < quota.totalQuotaBytes
    }

    fun getAvailableQualities(): List<RecordingQuality> {
        return recordingRepository.getAvailableQualities()
    }

    fun getPlaybackUrl(recording: Recording): String? {
        return recordingRepository.getPlaybackUrl(recording)
    }

    private fun refreshUiState() {
        _uiState.value = RecordingUiState(
            recordings = _recordings.value,
            schedules = _schedules.value,
            quota = _quota.value,
            retentionDays = _retentionDays.value,
            defaultQuality = _defaultQuality.value,
            isLoading = _isLoading.value,
            error = _error.value
        )
    }

    data class RecordingUiState(
        val recordings: List<Recording> = emptyList(),
        val schedules: List<RecordingSchedule> = emptyList(),
        val quota: QuotaInfo? = null,
        val retentionDays: Int? = null,
        val defaultQuality: RecordingQuality? = null,
        val isLoading: Boolean = false,
        val error: String? = null
    )
}

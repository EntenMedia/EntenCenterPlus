package de.entencenter.tv.ui.offline

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.local.LocalCacheManager
import de.entencenter.core.data.model.CachedMediaItem
import de.entencenter.core.data.repository.NasRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OfflineUiState(
    val items: List<CachedMediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val error: String? = null,
    val lastSyncTimestamp: Long = 0
)

@HiltViewModel
class OfflineViewModel @Inject constructor(
    application: Application,
    private val localCacheManager: LocalCacheManager,
    private val nasRepository: NasRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(OfflineUiState())
    val uiState: StateFlow<OfflineUiState> = _uiState.asStateFlow()

    fun loadOfflineItems() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val items = withContext(Dispatchers.IO) {
                    localCacheManager.getOfflineItems()
                }
                _uiState.update { it.copy(items = items, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Offline-Inhalte konnten nicht geladen werden"
                    )
                }
            }
        }
    }

    fun syncWithNas() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, error = null) }
            try {
                withContext(Dispatchers.IO) {
                    localCacheManager.synchronizeOfflineCache(nasRepository)
                }
                loadOfflineItems()
                _uiState.update { it.copy(isSyncing = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        error = e.message ?: "Synchronisation mit NAS fehlgeschlagen"
                    )
                }
            }
        }
    }

    fun removeOfflineItem(item: CachedMediaItem) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    localCacheManager.removeOfflineItem(item)
                }
                loadOfflineItems()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Element konnte nicht entfernt werden")
                }
            }
        }
    }

    fun deleteItem(item: CachedMediaItem) {
        removeOfflineItem(item)
    }

    fun clearBuffer() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                withContext(Dispatchers.IO) {
                    localCacheManager.clearOfflineCache()
                }
                loadOfflineItems()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Buffer konnte nicht geleert werden"
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

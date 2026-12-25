package de.entencenter.mobile.ui.offline

import android.content.Context
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.StateFlow
import dagger.hilt.android.qualifiers.ApplicationContext
import de.entencenter.core.data.local.LocalCacheManager
import de.entencenter.core.data.model.CachedMediaItem
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.repository.NasRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class OfflineUiState(
    val isOfflineMode: Boolean = false,
    val items: List<CachedMediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val lastSyncTime: Long? = null,
    val bufferUsedBytes: Long = 0,
    val bufferLimitBytes: Long = 0
)

@HiltViewModel
class OfflineViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val nasRepository: NasRepository,
    private val cacheManager: LocalCacheManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(OfflineUiState())
    val uiState: StateFlow<OfflineUiState> = _uiState.asStateFlow()

    init {
        loadCacheState()
    }

    private fun loadCacheState() {
        viewModelScope.launch {
            try {
                val items = cacheManager.getCachedItems()
                val used = cacheManager.getCacheSizeBytes()
                val limit = cacheManager.getAvailableSpaceBytes()
                _uiState.update { it.copy(
                    items = items,
                    bufferUsedBytes = used,
                    bufferLimitBytes = limit,
                    error = null
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Fehler beim Laden des Offline-Caches"
                )}
            }
        }
    }

    fun toggleOfflineMode() {
        _uiState.update { it.copy(isOfflineMode = !it.isOfflineMode) }
    }

    fun syncWithNas() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                withContext(Dispatchers.IO) {
                    if (!nasRepository.isAvailable()) {
                        throw IllegalStateException("NAS ist nicht erreichbar")
                    }
                    nasRepository.synchronizeOfflineCatalog()
                    cacheManager.syncWithNas()
                }
                loadCacheState()
                _uiState.update { it.copy(
                    isLoading = false,
                    lastSyncTime = System.currentTimeMillis()
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = e.message ?: "Synchronisation mit NAS fehlgeschlagen"
                )}
            }
        }
    }

    fun cacheItem(item: MediaItem) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    cacheManager.cacheMediaItem(item)
                }
                loadCacheState()
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Element konnte nicht zwischengespeichert werden"
                )}
            }
        }
    }

    fun removeCachedItem(itemId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    cacheManager.removeCachedItem(itemId)
                }
                loadCacheState()
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Element konnte nicht aus dem Cache entfernt werden"
                )}
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    cacheManager.clearCache()
                }
                loadCacheState()
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    error = e.message ?: "Cache konnte nicht geleert werden"
                )}
            }
        }
    }

    fun isNasAvailable(): Boolean {
        return nasRepository.isAvailable()
    }

    override fun onCleared() {
        super.onCleared()
    }
}

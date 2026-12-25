package de.entencenter.mobile.ui.main

import android.app.Application
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.NasDevice
import de.entencenter.core.data.model.UserProfile
import de.entencenter.core.data.repository.MediaLibraryRepository
import de.entencenter.core.data.repository.NasRepository
import de.entencenter.core.data.repository.UserProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    application: Application,
    private val userProfileRepository: UserProfileRepository,
    private val nasRepository: NasRepository,
    private val mediaLibraryRepository: MediaLibraryRepository
) : AndroidViewModel(application) {

    sealed class NavigationItem(val route: String, val label: String) {
        object Mediathek : NavigationItem("mediathek", "Mediathek")
        object LiveTv : NavigationItem("livetv", "Live-TV")
        object Recordings : NavigationItem("aufnahmen", "Aufnahmen")
        object Assistant : NavigationItem("assistent", "Assistent")
        object Settings : NavigationItem("einstellungen", "Einstellungen")
    }

    data class UiState(
        val currentProfile: UserProfile? = null,
        val profiles: List<UserProfile> = emptyList(),
        val nasDevices: List<NasDevice> = emptyList(),
        val selectedNas: NasDevice? = null,
        val isNasOnline: Boolean = false,
        val navigationItem: NavigationItem = NavigationItem.Mediathek,
        val selectedDestination: NavigationItem = NavigationItem.Mediathek,
        val mediaItemCount: Int = 0,
        val watchlistCount: Int = 0,
        val continueWatchingCount: Int = 0,
        val isLoading: Boolean = false,
        val error: String? = null,
        val nasError: String? = null,
        val showNasPicker: Boolean = false
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiState()
    )

    init {
        viewModelScope.launch {
            userProfileRepository.profiles().collect { profiles ->
                val current = profiles.firstOrNull { it.isCurrent } ?: profiles.firstOrNull()
                _uiState.update { it.copy(profiles = profiles, currentProfile = current) }
            }
        }

        viewModelScope.launch {
            combine(
                nasRepository.devices(),
                nasRepository.isOnline()
            ) { devices, online ->
                devices to online
            }.collect { (devices, online) ->
                val selected = devices.firstOrNull { it.isConnected } ?: devices.firstOrNull()
                _uiState.update {
                    it.copy(
                        nasDevices = devices,
                        selectedNas = selected,
                        isNasOnline = online
                    )
                }
            }
        }

        refreshCounts()
    }

    fun selectProfile(profile: UserProfile) {
        viewModelScope.launch {
            userProfileRepository.setCurrentProfile(profile.id)
            _uiState.update { it.copy(currentProfile = profile) }
            refreshCounts()
        }
    }

    fun selectNas(device: NasDevice) {
        viewModelScope.launch {
            nasRepository.connect(device.id)
            _uiState.update { it.copy(selectedNas = device, showNasPicker = false, nasError = null) }
            refreshCounts()
        }
    }

    fun setNavigationItem(item: NavigationItem) {
        _uiState.update { it.copy(navigationItem = item, selectedDestination = item) }
    }

    fun refresh() {
        refreshCounts()
        nasRepository.refresh()
    }

    fun retry() {
        viewModelScope.launch {
            _uiState.update { it.copy(error = null, nasError = null, isLoading = true) }
            try {
                refreshCounts()
                nasRepository.refresh()
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Wiederholung fehlgeschlagen") }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            userProfileRepository.signOut()
            nasRepository.disconnectAll()
            _uiState.update { UiState() }
        }
    }

    fun hideNasPicker() {
        _uiState.update { it.copy(showNasPicker = false) }
    }

    fun clearNasError() {
        _uiState.update { it.copy(nasError = null) }
    }

    fun retryNasConnection() {
        val device = _uiState.value.selectedNas
        if (device == null) {
            _uiState.update { it.copy(nasError = "Kein NAS ausgewählt") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(nasError = null, isLoading = true) }
            try {
                nasRepository.connect(device.id)
                _uiState.update {
                    it.copy(
                        selectedNas = device,
                        isNasOnline = true,
                        isLoading = false,
                        nasError = null,
                        showNasPicker = false
                    )
                }
                refreshCounts()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        nasError = e.message ?: "NAS-Verbindung fehlgeschlagen"
                    )
                }
            }
        }
    }

    fun openNasSettings() {
        _uiState.update {
            it.copy(
                navigationItem = NavigationItem.Settings,
                selectedDestination = NavigationItem.Settings
            )
        }
    }

    private fun refreshCounts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val mediaCount = mediaLibraryRepository.countItems()
                _uiState.update { it.copy(mediaItemCount = mediaCount, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Unbekannter Fehler") }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
    }
}

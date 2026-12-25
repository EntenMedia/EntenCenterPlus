package de.entencenter.mobile.ui.nas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.core.data.repository.NasRepository
import de.entencenter.core.data.repository.UserProfileRepository
import de.entencenter.core.network.nas.NasConfig
import de.entencenter.core.network.nas.NasConnectionTestResult
import de.entencenter.core.network.nas.NasDevice
import de.entencenter.core.network.nas.NasException
import de.entencenter.core.network.nas.NasResult
import de.entencenter.core.security.CredentialStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class NasUiState {
    object Loading : NasUiState()
    data class Success(val devices: List<NasDevice>) : NasUiState()
    data class Error(val exception: Throwable) : NasUiState()
}

sealed class ConnectionTestState {
    object Idle : ConnectionTestState()
    object Testing : ConnectionTestState()
    data class Success(val result: NasConnectionTestResult) : ConnectionTestState()
    data class Error(val exception: Throwable) : ConnectionTestState()
}

sealed class NasSetupState {
    object Idle : NasSetupState()
    object Saving : NasSetupState()
    data class Success(val device: NasDevice) : NasSetupState()
    data class Error(val exception: Throwable) : NasSetupState()
}

@HiltViewModel
class NasViewModel @Inject constructor(
    application: Application,
    private val nasRepository: NasRepository,
    private val userProfileRepository: UserProfileRepository,
    private val credentialStore: CredentialStore
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<NasUiState>(NasUiState.Loading)
    val uiState: StateFlow<NasUiState> = _uiState.asStateFlow()

    private val _testState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val testState: StateFlow<ConnectionTestState> = _testState.asStateFlow()

    private val _setupState = MutableStateFlow<NasSetupState>(NasSetupState.Idle)
    val setupState: StateFlow<NasSetupState> = _setupState.asStateFlow()

    init {
        loadNasDevices()
    }

    fun loadNasDevices() {
        viewModelScope.launch {
            _uiState.value = NasUiState.Loading
            try {
                val devices = nasRepository.getNasDevices()
                _uiState.value = NasUiState.Success(devices)
            } catch (e: Exception) {
                _uiState.value = NasUiState.Error(e)
            }
        }
    }

    fun testConnection(config: NasConfig) {
        viewModelScope.launch {
            _testState.value = ConnectionTestState.Testing
            try {
                val result = nasRepository.testConnection(config)
                when (result) {
                    is NasResult.Success -> {
                        _testState.value = ConnectionTestState.Success(result.data)
                    }
                    is NasResult.Error -> {
                        _testState.value = ConnectionTestState.Error(
                            result.exception ?: NasException("Verbindungstest fehlgeschlagen")
                        )
                    }
                }
            } catch (e: Exception) {
                _testState.value = ConnectionTestState.Error(e)
            }
        }
    }

    fun addNasDevice(config: NasConfig, password: String?) {
        viewModelScope.launch {
            _setupState.value = NasSetupState.Saving
            try {
                password?.let { pwd ->
                    credentialStore.storeCredential(config.id, pwd)
                }
                val result = nasRepository.addNasDevice(config)
                when (result) {
                    is NasResult.Success -> {
                        _setupState.value = NasSetupState.Success(result.data)
                        loadNasDevices()
                    }
                    is NasResult.Error -> {
                        _setupState.value = NasSetupState.Error(
                            result.exception ?: NasException("NAS konnte nicht hinzugefügt werden")
                        )
                    }
                }
            } catch (e: Exception) {
                _setupState.value = NasSetupState.Error(e)
            }
        }
    }

    fun updateNasDevice(config: NasConfig, password: String?) {
        viewModelScope.launch {
            _setupState.value = NasSetupState.Saving
            try {
                password?.let { pwd ->
                    credentialStore.storeCredential(config.id, pwd)
                }
                val result = nasRepository.updateNasDevice(config)
                when (result) {
                    is NasResult.Success -> {
                        _setupState.value = NasSetupState.Success(result.data)
                        loadNasDevices()
                    }
                    is NasResult.Error -> {
                        _setupState.value = NasSetupState.Error(
                            result.exception ?: NasException("NAS konnte nicht aktualisiert werden")
                        )
                    }
                }
            } catch (e: Exception) {
                _setupState.value = NasSetupState.Error(e)
            }
        }
    }

    fun removeNasDevice(deviceId: String) {
        viewModelScope.launch {
            _uiState.value = NasUiState.Loading
            try {
                val result = nasRepository.removeNasDevice(deviceId)
                when (result) {
                    is NasResult.Success -> {
                        credentialStore.deleteCredential(deviceId)
                        loadNasDevices()
                    }
                    is NasResult.Error -> {
                        _uiState.value = NasUiState.Error(
                            result.exception ?: NasException("NAS konnte nicht entfernt werden")
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = NasUiState.Error(e)
            }
        }
    }

    fun associateProfile(deviceId: String, profileId: String) {
        viewModelScope.launch {
            try {
                userProfileRepository.associateNas(deviceId, profileId)
                loadNasDevices()
            } catch (e: Exception) {
                _uiState.value = NasUiState.Error(e)
            }
        }
    }

    fun clearTestState() {
        _testState.value = ConnectionTestState.Idle
    }

    fun clearSetupState() {
        _setupState.value = NasSetupState.Idle
    }

    fun clearError() {
        if (_uiState.value is NasUiState.Error) {
            _uiState.value = NasUiState.Success(emptyList())
        }
    }
}

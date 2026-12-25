package de.entencenter.tv.ui.nas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.repository.NasRepositoryImpl
import de.entencenter.core.network.nas.NasConfig
import de.entencenter.core.network.nas.NasCredential
import de.entencenter.core.network.nas.NasDevice
import de.entencenter.core.network.nas.NasException
import de.entencenter.core.network.nas.NasProtocol
import de.entencenter.core.network.nas.NasResult
import de.entencenter.core.security.CredentialStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NasViewModel @Inject constructor(
    application: Application,
    private val nasRepository: NasRepositoryImpl,
    private val credentialStore: CredentialStore
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(NasUiState())
    val uiState: StateFlow<NasUiState> = _uiState.asStateFlow()

    init {
        loadNasList()
    }

    fun loadNasList() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val devices = nasRepository.getNasDevices()
                _uiState.update { it.copy(nasList = devices, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = errorMessage(e)) }
            }
        }
    }

    fun selectProtocol(protocol: NasProtocol) {
        _uiState.update { it.copy(
            step = NasSetupStep.CONNECTION_DETAILS,
            error = null,
            currentConfig = NasConfig(
                id = null,
                name = "",
                protocol = protocol,
                host = "",
                port = defaultPort(protocol),
                lanAddress = null,
                remoteAddress = null,
                wakeOnLan = false,
                remoteAccessAllowed = false,
                bufferSizeKb = 1024
            ),
            currentCredential = null
        )}
    }

    fun updateConnectionDetails(name: String, host: String, port: Int) {
        val config = _uiState.value.currentConfig ?: return
        _uiState.update { it.copy(
            currentConfig = config.copy(name = name, host = host, port = port),
            error = null
        )}
    }

    fun updateAddresses(lanAddress: String?, remoteAddress: String?) {
        val config = _uiState.value.currentConfig ?: return
        _uiState.update { it.copy(
            currentConfig = config.copy(lanAddress = lanAddress, remoteAddress = remoteAddress),
            error = null
        )}
    }

    fun updateWakeOnLan(enabled: Boolean) {
        val config = _uiState.value.currentConfig ?: return
        _uiState.update { it.copy(
            currentConfig = config.copy(wakeOnLan = enabled),
            error = null
        )}
    }

    fun updateRemoteAccess(allowed: Boolean) {
        val config = _uiState.value.currentConfig ?: return
        _uiState.update { it.copy(
            currentConfig = config.copy(remoteAccessAllowed = allowed),
            error = null
        )}
    }

    fun updateAuthentication(username: String?, password: String?, authType: NasAuthType) {
        val credential = NasCredential(
            nasId = _uiState.value.currentConfig?.id ?: "",
            username = username,
            password = password,
            authType = authType,
            domain = null,
            createdAt = System.currentTimeMillis()
        )
        _uiState.update { it.copy(currentCredential = credential, error = null) }
    }

    fun testConnection() {
        val config = _uiState.value.currentConfig ?: return
        val credential = _uiState.value.currentCredential
        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true, error = null, testResult = null) }
            try {
                val result = nasRepository.testConnection(config, credential)
                val testResult = toTestResult(result)
                _uiState.update { it.copy(isTesting = false, testResult = testResult) }
                if (testResult.success) {
                    _uiState.update { it.copy(step = NasSetupStep.COMPLETED) }
                } else {
                    _uiState.update { it.copy(step = NasSetupStep.CONNECTION_TEST) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isTesting = false,
                    testResult = NasTestResult(
                        success = false,
                        message = errorMessage(e),
                        exception = e as? NasException
                    )
                )}
            }
        }
    }

    fun saveNas() {
        val config = _uiState.value.currentConfig ?: return
        val credential = _uiState.value.currentCredential
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val nasId = nasRepository.saveNas(config, credential)
                credentialStore.storeCredential(nasId, credential)
                loadNasList()
                _uiState.update { it.copy(isLoading = false, step = NasSetupStep.COMPLETED) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = errorMessage(e)) }
            }
        }
    }

    fun deleteNas(nasId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                nasRepository.deleteNas(nasId)
                credentialStore.deleteCredential(nasId)
                loadNasList()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = errorMessage(e)) }
            }
        }
    }

    fun retryTest() {
        testConnection()
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun selectNasForEdit(nas: NasDevice) {
        _uiState.update { it.copy(
            step = NasSetupStep.CONNECTION_DETAILS,
            error = null,
            currentConfig = NasConfig(
                id = nas.id,
                name = nas.name,
                protocol = nas.protocol,
                host = nas.host,
                port = nas.port,
                lanAddress = nas.lanAddress,
                remoteAddress = nas.remoteAddress,
                wakeOnLan = nas.wakeOnLan,
                remoteAccessAllowed = nas.remoteAccessAllowed,
                bufferSizeKb = nas.bufferSizeKb
            ),
            currentCredential = null
        )}
    }

    private fun toTestResult(result: NasResult): NasTestResult {
        return when (result) {
            is NasResult.Success -> NasTestResult(
                success = true,
                reachable = true,
                authenticated = true,
                hasPermissions = true,
                message = "Verbindung erfolgreich"
            )
            is NasResult.Failure -> NasTestResult(
                success = false,
                reachable = result.reachable,
                authenticated = result.authenticated,
                hasPermissions = result.hasPermissions,
                message = result.exception?.message ?: "Verbindungstest fehlgeschlagen",
                exception = result.exception
            )
        }
    }

    private fun errorMessage(e: Throwable): String {
        return when (e) {
            is NasException -> e.message ?: "NAS-Fehler"
            else -> e.message ?: "Unbekannter Fehler"
        }
    }

    private fun defaultPort(protocol: NasProtocol): Int = when (protocol) {
        NasProtocol.SMB -> 445
        NasProtocol.WEBDAV -> 443
        NasProtocol.FTP -> 21
        NasProtocol.FTPS -> 990
        NasProtocol.SFTP -> 22
        NasProtocol.MANUFACTURER_API -> 443
        NasProtocol.UPNP_DLNA -> 1900
        NasProtocol.NFS -> 2049
    }
}

data class NasUiState(
    val nasList: List<NasDevice> = emptyList(),
    val isLoading: Boolean = false,
    val isTesting: Boolean = false,
    val error: String? = null,
    val testResult: NasTestResult? = null,
    val currentConfig: NasConfig? = null,
    val currentCredential: NasCredential? = null,
    val step: NasSetupStep = NasSetupStep.PROTOCOL_SELECT
)

enum class NasSetupStep {
    PROTOCOL_SELECT,
    CONNECTION_DETAILS,
    AUTHENTICATION,
    CONNECTION_TEST,
    COMPLETED
}

data class NasTestResult(
    val success: Boolean,
    val reachable: Boolean = false,
    val authenticated: Boolean = false,
    val hasPermissions: Boolean = false,
    val message: String = "",
    val exception: NasException? = null
)

enum class NasAuthType {
    PASSWORD,
    GUEST,
    TOTP,
    API_TOKEN,
    SSH_KEY,
    DOMAIN
}

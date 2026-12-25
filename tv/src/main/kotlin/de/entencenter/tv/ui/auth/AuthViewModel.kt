package de.entencenter.tv.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.LoginSession
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val session: LoginSession) : AuthUiState()
    data class Error(val message: String, val canRetry: Boolean = true) : AuthUiState()
    data class RequiresTotp(val username: String, val challengeId: String?) : AuthUiState()
    data class RequiresSshKeyPassphrase(val keyData: ByteArray) : AuthUiState()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    application: Application,
    private val authRepository: AuthRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _session = MutableStateFlow<LoginSession?>(null)
    val session: StateFlow<LoginSession?> = _session.asStateFlow()

    private val _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    private val _nasCredential = MutableStateFlow<NasCredential?>(null)
    val nasCredential: StateFlow<NasCredential?> = _nasCredential.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentSession.collect { current ->
                _session.value = current
                _isAuthenticated.value = current != null && current.isValid
                if (current != null && current.isValid) {
                    _uiState.value = AuthUiState.Success(current)
                } else if (_uiState.value !is AuthUiState.Loading) {
                    _uiState.value = AuthUiState.Idle
                }
            }
        }
    }

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error("Benutzername und Passwort sind erforderlich.", false)
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val session = authRepository.login(username, password)
                onLoginSuccess(session)
            } catch (e: TotpRequiredException) {
                _uiState.value = AuthUiState.RequiresTotp(username, e.challengeId)
            } catch (e: SshKeyPassphraseRequiredException) {
                _uiState.value = AuthUiState.RequiresSshKeyPassphrase(e.keyData)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Anmeldung fehlgeschlagen.", true)
            }
        }
    }

    fun loginGuest() {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val session = authRepository.loginGuest()
                onLoginSuccess(session)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Gastanmeldung fehlgeschlagen.", true)
            }
        }
    }

    fun loginTotp(username: String, password: String, totpCode: String) {
        if (totpCode.isBlank()) {
            _uiState.value = AuthUiState.Error("Bitte geben Sie den TOTP-Code ein.", false)
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val session = authRepository.loginTotp(username, password, totpCode)
                onLoginSuccess(session)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "TOTP-Anmeldung fehlgeschlagen.", true)
            }
        }
    }

    fun loginApiToken(token: String) {
        if (token.isBlank()) {
            _uiState.value = AuthUiState.Error("API-Token ist erforderlich.", false)
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val session = authRepository.loginApiToken(token)
                onLoginSuccess(session)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "API-Token-Anmeldung fehlgeschlagen.", true)
            }
        }
    }

    fun loginSshKey(keyData: ByteArray, passphrase: String?) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val session = authRepository.loginSshKey(keyData, passphrase)
                onLoginSuccess(session)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "SSH-Schlüssel-Anmeldung fehlgeschlagen.", true)
            }
        }
    }

    fun tokenlessHomeLogin(nasId: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val session = authRepository.tokenlessHomeLogin(nasId)
                onLoginSuccess(session)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Tokenlose Anmeldung fehlgeschlagen.", true)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                authRepository.logout()
                _session.value = null
                _isAuthenticated.value = false
                _nasCredential.value = null
                _uiState.value = AuthUiState.Idle
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Abmeldung fehlgeschlagen.", true)
            }
        }
    }

    fun saveNasCredential(nasId: String, username: String, password: String?, token: String?) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val credential = NasCredential(
                    nasId = nasId,
                    username = username,
                    password = password,
                    token = token,
                    updatedAt = System.currentTimeMillis()
                )
                authRepository.saveNasCredential(nasId, credential)
                _nasCredential.value = credential
                _uiState.value = AuthUiState.Idle
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Anmeldedaten konnten nicht gespeichert werden.", true)
            }
        }
    }

    fun loadNasCredential(nasId: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val credential = authRepository.getNasCredential(nasId)
                _nasCredential.value = credential
                if (credential != null) {
                    _uiState.value = AuthUiState.Idle
                } else {
                    _uiState.value = AuthUiState.Error("Keine Anmeldedaten für dieses NAS gefunden.", false)
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Laden der Anmeldedaten fehlgeschlagen.", true)
            }
        }
    }

    fun deleteNasCredential(nasId: String) {
        viewModelScope.launch {
            try {
                authRepository.deleteNasCredential(nasId)
                _nasCredential.value = null
                _uiState.value = AuthUiState.Idle
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Löschen der Anmeldedaten fehlgeschlagen.", true)
            }
        }
    }

    fun clearError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.Idle
        }
    }

    fun refreshSession() {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val current = authRepository.currentSession.value
                if (current != null && current.isValid) {
                    onLoginSuccess(current)
                } else {
                    _session.value = null
                    _isAuthenticated.value = false
                    _uiState.value = AuthUiState.Idle
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Sitzung konnte nicht aktualisiert werden.", true)
            }
        }
    }

    private fun onLoginSuccess(session: LoginSession) {
        _session.value = session
        _isAuthenticated.value = session.isValid
        _uiState.value = AuthUiState.Success(session)
    }
}

class TotpRequiredException(val challengeId: String?) : Exception("TOTP erforderlich")

class SshKeyPassphraseRequiredException(val keyData: ByteArray) : Exception("SSH-Schlüssel-Passphrase erforderlich")

package de.entencenter.mobile.ui.auth

import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.LoginSession
import de.entencenter.core.data.repository.AuthRepository
import de.entencenter.core.security.CredentialStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val session: LoginSession? = null,
    val requiresTwoFactor: Boolean = false,
    val twoFactorProvider: String? = null,
    val isAuthenticated: Boolean = false,
    val tokenlessAvailable: Boolean = false
)

sealed class AuthEvent {
    object LoggedOut : AuthEvent()
    data class SessionRestored(val session: LoginSession) : AuthEvent()
    data class TwoFactorRequired(val provider: String, val sessionId: String) : AuthEvent()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val credentialStore: CredentialStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _event = MutableSharedFlow<AuthEvent>(replay = 0, extraBuffer = 0)
    val event: SharedFlow<AuthEvent> = _event.asSharedFlow()

    init {
        viewModelScope.launch {
            restoreSession()
        }
    }

    private fun restoreSession() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        try {
            val session = authRepository.getStoredSession()
            if (session != null && session.isValid()) {
                _uiState.update {
                    it.copy(
                        session = session,
                        isAuthenticated = true,
                        isLoading = false,
                        requiresTwoFactor = false
                    )
                }
                _event.emit(AuthEvent.SessionRestored(session))
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tokenlessAvailable = authRepository.isTokenlessHomeNetworkAvailable()
                    )
                }
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    error = e.message ?: "Sitzung konnte nicht wiederhergestellt werden",
                    isLoading = false
                )
            }
        }
    }

    fun login(username: String, password: String, domain: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, requiresTwoFactor = false) }
            try {
                val result = authRepository.login(username, password, domain)
                when (result) {
                    is AuthRepository.Result.Success -> {
                        credentialStore.storeSession(result.session)
                        _uiState.update {
                            it.copy(
                                session = result.session,
                                isAuthenticated = true,
                                isLoading = false,
                                requiresTwoFactor = false,
                                error = null
                            )
                        }
                        _event.emit(AuthEvent.SessionRestored(result.session))
                    }
                    is AuthRepository.Result.TwoFactorRequired -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                requiresTwoFactor = true,
                                twoFactorProvider = result.provider,
                                error = null
                            )
                        }
                        _event.emit(AuthEvent.TwoFactorRequired(result.provider, result.sessionId))
                    }
                    is AuthRepository.Result.Failure -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                requiresTwoFactor = false,
                                error = result.message
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        requiresTwoFactor = false,
                        error = e.message ?: "Anmeldung fehlgeschlagen"
                    )
                }
            }
        }
    }

    fun loginGuest() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, requiresTwoFactor = false) }
            try {
                val session = authRepository.loginGuest()
                credentialStore.storeSession(session)
                _uiState.update {
                    it.copy(session = session, isAuthenticated = true, isLoading = false, error = null)
                }
                _event.emit(AuthEvent.SessionRestored(session))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Gastanmeldung fehlgeschlagen"
                    )
                }
            }
        }
    }

    fun loginApiToken(token: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, requiresTwoFactor = false) }
            try {
                val session = authRepository.loginApiToken(token)
                credentialStore.storeSession(session)
                _uiState.update {
                    it.copy(session = session, isAuthenticated = true, isLoading = false, error = null)
                }
                _event.emit(AuthEvent.SessionRestored(session))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "API-Token-Anmeldung fehlgeschlagen"
                    )
                }
            }
        }
    }

    fun loginSshKey(privateKey: String, passphrase: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, requiresTwoFactor = false) }
            try {
                val session = authRepository.loginSshKey(privateKey, passphrase)
                credentialStore.storeSession(session)
                _uiState.update {
                    it.copy(session = session, isAuthenticated = true, isLoading = false, error = null)
                }
                _event.emit(AuthEvent.SessionRestored(session))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "SSH-Anmeldung fehlgeschlagen"
                    )
                }
            }
        }
    }

    fun loginTotp(username: String, code: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, requiresTwoFactor = false) }
            try {
                val session = authRepository.loginTotp(username, code)
                credentialStore.storeSession(session)
                _uiState.update {
                    it.copy(
                        session = session,
                        isAuthenticated = true,
                        isLoading = false,
                        requiresTwoFactor = false,
                        error = null
                    )
                }
                _event.emit(AuthEvent.SessionRestored(session))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        requiresTwoFactor = true,
                        error = e.message ?: "TOTP-Anmeldung fehlgeschlagen"
                    )
                }
            }
        }
    }

    fun verifyTwoFactor(sessionId: String, code: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val session = authRepository.verifyTwoFactor(sessionId, code)
                credentialStore.storeSession(session)
                _uiState.update {
                    it.copy(
                        session = session,
                        isAuthenticated = true,
                        isLoading = false,
                        requiresTwoFactor = false,
                        twoFactorProvider = null,
                        error = null
                    )
                }
                _event.emit(AuthEvent.SessionRestored(session))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        requiresTwoFactor = true,
                        error = e.message ?: "Zwei-Faktor-Code ungültig"
                    )
                }
            }
        }
    }

    fun loginTokenlessHomeNetwork() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, requiresTwoFactor = false) }
            try {
                val session = authRepository.loginTokenlessHomeNetwork()
                credentialStore.storeSession(session)
                _uiState.update {
                    it.copy(
                        session = session,
                        isAuthenticated = true,
                        isLoading = false,
                        tokenlessAvailable = false,
                        error = null
                    )
                }
                _event.emit(AuthEvent.SessionRestored(session))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tokenlessAvailable = false,
                        error = e.message ?: "Tokenlose Anmeldung im Heimnetz nicht verfügbar"
                    )
                }
            }
        }
    }

    fun refreshSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val session = authRepository.refreshSession()
                credentialStore.storeSession(session)
                _uiState.update {
                    it.copy(session = session, isAuthenticated = true, isLoading = false, error = null)
                }
                _event.emit(AuthEvent.SessionRestored(session))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        session = null,
                        error = e.message ?: "Sitzung konnte nicht erneuert werden"
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                authRepository.logout()
                credentialStore.clearSession()
                _uiState.update {
                    it.copy(
                        session = null,
                        isAuthenticated = false,
                        isLoading = false,
                        requiresTwoFactor = false,
                        twoFactorProvider = null,
                        error = null
                    )
                }
                _event.emit(AuthEvent.LoggedOut)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Abmeldung fehlgeschlagen")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun checkTokenlessAvailability() {
        viewModelScope.launch {
            try {
                val available = authRepository.isTokenlessHomeNetworkAvailable()
                _uiState.update { it.copy(tokenlessAvailable = available) }
            } catch (e: Exception) {
                _uiState.update { it.copy(tokenlessAvailable = false) }
            }
        }
    }
}

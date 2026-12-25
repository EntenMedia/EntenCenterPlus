package de.entencenter.mobile.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.data.model.UserProfile
import de.entencenter.core.data.repository.AuthRepository
import de.entencenter.core.data.repository.NasRepository
import de.entencenter.core.data.repository.UserProfileRepository
import de.entencenter.core.network.nas.NasConnectionResult
import de.entencenter.core.security.CredentialStore
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

data class NasSetupData(
    val protocol: String,
    val host: String,
    val port: Int,
    val username: String? = null,
    val password: String? = null,
    val useRemoteAddress: Boolean = false,
    val remoteHost: String? = null,
    val remotePort: Int? = null
)

data class ProfileSetupData(
    val name: String,
    val fskRating: Int,
    val profileImageUri: String? = null
)

enum class OnboardingStep {
    WELCOME,
    NAS_PROTOCOL_SELECT,
    NAS_SETUP,
    NAS_CONNECTION_TEST,
    PROFILE_CREATE,
    PERMISSIONS,
    FINISH
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val nasSetupData: NasSetupData? = null,
    val profileSetupData: ProfileSetupData? = null,
    val nasCredential: NasCredential? = null,
    val userProfile: UserProfile? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val connectionResult: NasConnectionResult? = null,
    val canProceed: Boolean = false
)

sealed class OnboardingEvent {
    object NavigateNext : OnboardingEvent()
    object NavigateBack : OnboardingEvent()
    data class NasConfigured(val credential: NasCredential) : OnboardingEvent()
    data class ProfileCreated(val profile: UserProfile) : OnboardingEvent()
    object OnboardingCompleted : OnboardingEvent()
}

class OnboardingViewModel @Inject constructor(
    private val nasRepository: NasRepository,
    private val userProfileRepository: UserProfileRepository,
    private val authRepository: AuthRepository,
    private val credentialStore: CredentialStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<OnboardingEvent>(replay = 0, extraBuffer = 1)
    val events: SharedFlow<OnboardingEvent> = _events.asSharedFlow()

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            errorMessage = throwable.message ?: "Unbekannter Fehler während der Einrichtung"
        )
    }

    fun nextStep() {
        val current = _uiState.value.step
        val next = when (current) {
            OnboardingStep.WELCOME -> OnboardingStep.NAS_PROTOCOL_SELECT
            OnboardingStep.NAS_PROTOCOL_SELECT -> OnboardingStep.NAS_SETUP
            OnboardingStep.NAS_SETUP -> OnboardingStep.NAS_CONNECTION_TEST
            OnboardingStep.NAS_CONNECTION_TEST -> OnboardingStep.PROFILE_CREATE
            OnboardingStep.PROFILE_CREATE -> OnboardingStep.PERMISSIONS
            OnboardingStep.PERMISSIONS -> OnboardingStep.FINISH
            OnboardingStep.FINISH -> OnboardingStep.FINISH
        }
        _uiState.value = _uiState.value.copy(step = next, errorMessage = null)
    }

    fun previousStep() {
        val current = _uiState.value.step
        val previous = when (current) {
            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
            OnboardingStep.NAS_PROTOCOL_SELECT -> OnboardingStep.WELCOME
            OnboardingStep.NAS_SETUP -> OnboardingStep.NAS_PROTOCOL_SELECT
            OnboardingStep.NAS_CONNECTION_TEST -> OnboardingStep.NAS_SETUP
            OnboardingStep.PROFILE_CREATE -> OnboardingStep.NAS_CONNECTION_TEST
            OnboardingStep.PERMISSIONS -> OnboardingStep.PROFILE_CREATE
            OnboardingStep.FINISH -> OnboardingStep.PERMISSIONS
        }
        _uiState.value = _uiState.value.copy(step = previous, errorMessage = null)
    }

    fun setNasSetupData(data: NasSetupData) {
        _uiState.value = _uiState.value.copy(
            nasSetupData = data,
            errorMessage = null,
            canProceed = data.host.isNotBlank() && data.port > 0
        )
    }

    fun setProfileSetupData(data: ProfileSetupData) {
        _uiState.value = _uiState.value.copy(
            profileSetupData = data,
            errorMessage = null,
            canProceed = data.name.isNotBlank() && data.fskRating in 0..18
        )
    }

    fun testNasConnection() {
        val data = _uiState.value.nasSetupData ?: return
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            errorMessage = null,
            connectionResult = null
        )

        viewModelScope.launch(exceptionHandler) {
            val credential = toNasCredential(data)
            val result = nasRepository.testConnection(credential)

            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(isLoading = false, connectionResult = result)
                when (result) {
                    is NasConnectionResult.Success -> {
                        _uiState.value = _uiState.value.copy(canProceed = true)
                    }
                    is NasConnectionResult.Failure -> {
                        _uiState.value = _uiState.value.copy(
                            errorMessage = result.message,
                            canProceed = false
                        )
                    }
                    is NasConnectionResult.Error -> {
                        _uiState.value = _uiState.value.copy(
                            errorMessage = result.message ?: "Verbindungstest fehlgeschlagen",
                            canProceed = false
                        )
                    }
                }
            }
        }
    }

    fun saveNasAndProceed() {
        val data = _uiState.value.nasSetupData ?: return
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch(exceptionHandler) {
            val credential = toNasCredential(data)
            val nasId = nasRepository.saveCredential(credential)

            credentialStore.storeNasCredential(credential)

            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    nasCredential = credential,
                    canProceed = true
                )
                _events.emit(OnboardingEvent.NasConfigured(credential))
                nextStep()
            }
        }
    }

    fun createProfileAndProceed() {
        val data = _uiState.value.profileSetupData ?: return
        val nasCredential = _uiState.value.nasCredential ?: return

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch(exceptionHandler) {
            val profile = UserProfile(
                id = UUID.randomUUID().toString(),
                name = data.name,
                fskRating = data.fskRating,
                profileImageUri = data.profileImageUri,
                nasId = nasCredential.id,
                createdAt = System.currentTimeMillis(),
                isAdmin = true
            )

            val profileId = userProfileRepository.createProfile(profile)
            val finalProfile = profile.copy(id = profileId)

            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    userProfile = finalProfile,
                    canProceed = true
                )
                _events.emit(OnboardingEvent.ProfileCreated(finalProfile))
                nextStep()
            }
        }
    }

    fun grantPermissions() {
        _uiState.value = _uiState.value.copy(canProceed = true, errorMessage = null)
        nextStep()
    }

    fun finishOnboarding() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch(exceptionHandler) {
            authRepository.markOnboardingCompleted()

            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(isLoading = false)
                _events.emit(OnboardingEvent.OnboardingCompleted)
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun retryConnection() {
        testNasConnection()
    }

    private fun toNasCredential(data: NasSetupData): NasCredential {
        return NasCredential(
            id = UUID.randomUUID().toString(),
            name = "${data.protocol.toUpperCase()} ${data.host}",
            protocol = data.protocol,
            host = data.host,
            port = data.port,
            username = data.username,
            password = data.password,
            useRemoteAddress = data.useRemoteAddress,
            remoteHost = data.remoteHost,
            remotePort = data.remotePort,
            createdAt = System.currentTimeMillis()
        )
    }
}

package de.entencenter.tv.ui.onboarding

import android.app.Application
import androidx.annotation.MainThread
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.core.data.repository.AuthRepository
import de.entencenter.core.data.repository.NasRepository
import de.entencenter.core.data.repository.UserProfileRepository
import de.entencenter.core.data.model.NasCredential
import de.entencenter.core.data.model.UserProfile
import de.entencenter.core.security.CredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    application: Application,
    private val nasRepository: NasRepository,
    private val profileRepository: UserProfileRepository,
    private val authRepository: AuthRepository,
    private val credentialStore: CredentialStore
) : AndroidViewModel(application) {

    sealed class Step {
        object Welcome : Step()
        object NasSetup : Step()
        object NasConnectionTest : Step()
        object ProfileSelect : Step()
        object ProfileCreate : Step()
        object Permissions : Step()
        object Complete : Step()
    }

    sealed class UiState {
        object Loading : UiState()
        data class StepState(
            val step: Step,
            val nasCount: Int,
            val profileCount: Int,
            val isFirstStart: Boolean
        ) : UiState()
        data class Error(val message: String, val step: Step) : UiState()
        object Finished : UiState()
    }

    private val _uiState = MutableStateFlow<UiState>(
        UiState.StepState(Step.Welcome, 0, 0, true)
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var currentStep: Step = Step.Welcome

    init {
        viewModelScope.launch {
            refreshState()
        }
    }

    fun navigateTo(step: Step) {
        viewModelScope.launch {
            currentStep = step
            refreshState()
        }
    }

    fun nextStep() {
        viewModelScope.launch {
            currentStep = when (currentStep) {
                Step.Welcome -> Step.NasSetup
                Step.NasSetup -> Step.NasConnectionTest
                Step.NasConnectionTest -> if (profileRepository.getProfileCount() > 0) Step.ProfileSelect else Step.ProfileCreate
                Step.ProfileSelect -> Step.Permissions
                Step.ProfileCreate -> Step.Permissions
                Step.Permissions -> Step.Complete
                Step.Complete -> Step.Complete
            }
            refreshState()
        }
    }

    fun previousStep() {
        viewModelScope.launch {
            currentStep = when (currentStep) {
                Step.Welcome -> Step.Welcome
                Step.NasSetup -> Step.Welcome
                Step.NasConnectionTest -> Step.NasSetup
                Step.ProfileSelect -> Step.NasConnectionTest
                Step.ProfileCreate -> Step.ProfileSelect
                Step.Permissions -> Step.ProfileSelect
                Step.Complete -> Step.Permissions
            }
            refreshState()
        }
    }

    fun addNas(credential: NasCredential) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                withContext(Dispatchers.IO) {
                    nasRepository.addNas(credential)
                }
                val count = nasRepository.getNasCount()
                currentStep = Step.NasConnectionTest
                _uiState.value = UiState.StepState(currentStep, count, profileRepository.getProfileCount(), false)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "NAS konnte nicht hinzugefügt werden", currentStep)
            }
        }
    }

    fun testConnection(nasId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val ok = withContext(Dispatchers.IO) { nasRepository.testConnection(nasId) }
                if (ok) {
                    nextStep()
                } else {
                    _uiState.value = UiState.Error(
                        "Verbindungstest fehlgeschlagen. Bitte prüfen Sie Adresse, Anmeldedaten und Rechte.",
                        currentStep
                    )
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Verbindungstest fehlgeschlagen", currentStep)
            }
        }
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                withContext(Dispatchers.IO) {
                    authRepository.selectProfile(profileId)
                }
                currentStep = Step.Permissions
                refreshState()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Profil konnte nicht ausgewählt werden", currentStep)
            }
        }
    }

    fun createProfile(profile: UserProfile) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                withContext(Dispatchers.IO) {
                    profileRepository.createProfile(profile)
                    authRepository.createSession(profile.id)
                }
                currentStep = Step.Permissions
                refreshState()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Profil konnte nicht erstellt werden", currentStep)
            }
        }
    }

    fun requestPermissions() {
        viewModelScope.launch {
            currentStep = Step.Complete
            refreshState()
        }
    }

    fun finishOnboarding() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                authRepository.completeOnboarding()
                credentialStore.markOnboardingCompleted()
            }
            _uiState.value = UiState.Finished
        }
    }

    fun retry() {
        viewModelScope.launch {
            refreshState()
        }
    }

    @MainThread
    private fun refreshState() {
        viewModelScope.launch {
            val nasCount = nasRepository.getNasCount()
            val profileCount = profileRepository.getProfileCount()
            val isFirstStart = !credentialStore.isOnboardingCompleted()
            _uiState.value = UiState.StepState(currentStep, nasCount, profileCount, isFirstStart)
        }
    }
}

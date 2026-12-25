package de.entencenter.mobile.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.core.data.local.model.UserProfile
import de.entencenter.core.data.profile.ProfileRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun loadProfiles() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val profiles = profileRepository.getProfiles()
                val selectedProfile = profileRepository.getSelectedProfile()
                _uiState.value = ProfileUiState(
                    profiles = profiles,
                    selectedProfile = selectedProfile,
                    isLoading = false,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Profile konnten nicht geladen werden."
                    )
                }
            }
        }
    }

    fun selectProfile(profile: UserProfile) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                profileRepository.selectProfile(profile)
                _uiState.update {
                    it.copy(
                        selectedProfile = profile,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Profil konnte nicht ausgewählt werden."
                    )
                }
            }
        }
    }
}

data class ProfileUiState(
    val profiles: List<UserProfile> = emptyList(),
    val selectedProfile: UserProfile? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

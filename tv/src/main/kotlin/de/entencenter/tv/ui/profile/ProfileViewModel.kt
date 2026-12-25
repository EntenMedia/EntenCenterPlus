package de.entencenter.tv.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.core.data.local.dao.UserProfileDao
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.model.UserProfile
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    application: Application,
    private val userProfileDao: UserProfileDao
) : AndroidViewModel(application) {

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        _uiState.update { it.copy(isLoading = false, error = throwable.message ?: "Unbekannter Fehler") }
    }

    data class UiState(
        val profiles: List<UserProfile> = emptyList(),
        val selectedProfileId: String? = null,
        val isLoading: Boolean = false,
        val error: String? = null,
        val isEditing: Boolean = false,
        val editingProfile: UserProfile? = null,
        val editingName: String = "",
        val editingFskRating: FskRating = FskRating.FSK_0,
        val editingAvatarUrl: String? = null,
        val isMigrationDialogOpen: Boolean = false,
        val migrationTarget: UserProfile? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        loadProfiles()
    }

    fun loadProfiles() {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val profiles = userProfileDao.getProfiles()
                _uiState.update { it.copy(profiles = profiles, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Profile konnten nicht geladen werden") }
            }
        }
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                userProfileDao.selectProfile(profileId)
                _uiState.update { it.copy(selectedProfileId = profileId, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Profil konnte nicht ausgewählt werden") }
            }
        }
    }

    fun startEdit(profile: UserProfile?) {
        _uiState.update {
            it.copy(
                isEditing = true,
                editingProfile = profile,
                editingName = profile?.name ?: "",
                editingFskRating = profile?.fskRating ?: FskRating.FSK_0,
                editingAvatarUrl = profile?.avatarUri,
                error = null
            )
        }
    }

    fun cancelEdit() {
        _uiState.update {
            it.copy(
                isEditing = false,
                editingProfile = null,
                editingName = "",
                editingFskRating = FskRating.FSK_0,
                editingAvatarUrl = null,
                error = null
            )
        }
    }

    fun saveProfile(name: String, fskRating: FskRating, avatarUri: String?) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val now = System.currentTimeMillis()
                val profile = if (_uiState.value.editingProfile != null) {
                    _uiState.value.editingProfile!!.copy(
                        name = name,
                        fskRating = fskRating,
                        avatarUri = avatarUri,
                        updatedAt = now
                    )
                } else {
                    UserProfile(
                        id = java.util.UUID.randomUUID().toString(),
                        name = name,
                        fskRating = fskRating,
                        avatarUri = avatarUri,
                        createdAt = now,
                        updatedAt = now,
                        isAdmin = false
                    )
                }

                if (_uiState.value.editingProfile != null) {
                    userProfileDao.updateProfile(profile)
                } else {
                    userProfileDao.createProfile(profile)
                }

                _uiState.update {
                    it.copy(
                        isEditing = false,
                        editingProfile = null,
                        editingName = "",
                        editingFskRating = FskRating.FSK_0,
                        editingAvatarUrl = null,
                        isLoading = false
                    )
                }
                loadProfiles()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Profil konnte nicht gespeichert werden") }
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                userProfileDao.deleteProfile(profileId)
                _uiState.update { it.copy(isLoading = false) }
                loadProfiles()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Profil konnte nicht gelöscht werden") }
            }
        }
    }

    fun openMigrationDialog(profile: UserProfile) {
        _uiState.update { it.copy(isMigrationDialogOpen = true, migrationTarget = profile, error = null) }
    }

    fun closeMigrationDialog() {
        _uiState.update { it.copy(isMigrationDialogOpen = false, migrationTarget = null, error = null) }
    }

    fun migrateFsk(profileId: String, newFskRating: FskRating) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                userProfileDao.migrateFsk(profileId, newFskRating)
                _uiState.update { it.copy(isMigrationDialogOpen = false, migrationTarget = null, isLoading = false) }
                loadProfiles()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "FSK-Migration fehlgeschlagen") }
            }
        }
    }
}

package de.entencenter.core.data.repository

import android.content.Context
import de.entencenter.core.data.local.dao.UserProfileDao
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.model.UserProfile
import de.entencenter.core.security.EncryptedPreferencesDelegate
import de.entencenter.core.security.PasswordHasher
import de.entencenter.core.security.SecurityException
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

@Singleton
class UserProfileRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userProfileDao: UserProfileDao,
    private val passwordHasher: PasswordHasher,
    private val encryptedPreferences: EncryptedPreferencesDelegate
) {
    private val _currentProfile = MutableStateFlow<UserProfile?>(null)
    val currentProfile: Flow<UserProfile?> = _currentProfile.asStateFlow()

    suspend fun refreshProfile() {
        withContext(Dispatchers.IO) {
            _currentProfile.value = userProfileDao.getProfile().firstOrNull()
        }
    }

    suspend fun getActiveProfile(): UserProfile? = _currentProfile.value

    suspend fun observeProfile(): Flow<UserProfile?> = flow {
        emit(_currentProfile.value)
        emit(_currentProfile)
    }.flatMapLatest { it }

    suspend fun createProfile(
        username: String,
        fskRating: FskRating,
        pin: String? = null
    ): UserProfile = withContext(Dispatchers.IO) {
        val pinHash = pin?.let { passwordHasher.hash(it) }
        val profile = UserProfile(
            username = username,
            fskRating = fskRating,
            pinHash = pinHash,
            isParentalControlEnabled = pin != null,
            createdAt = System.currentTimeMillis()
        )
        val id = userProfileDao.insert(profile)
        val saved = profile.copy(id = id)
        _currentProfile.value = saved
        saved
    }

    suspend fun updateProfile(profile: UserProfile): Int = withContext(Dispatchers.IO) {
        val result = userProfileDao.update(profile)
        if (_currentProfile.value?.id == profile.id) {
            _currentProfile.value = profile
        }
        result
    }

    suspend fun updateFskRating(fskRating: FskRating): Int {
        val current = _currentProfile.value
            ?: throw SecurityException("Kein aktives Benutzerprofil vorhanden.")
        return updateProfile(current.copy(fskRating = fskRating))
    }

    suspend fun setParentalControlPin(pin: String): Int {
        val current = _currentProfile.value
            ?: throw SecurityException("Kein aktives Benutzerprofil vorhanden.")
        val pinHash = passwordHasher.hash(pin)
        val updated = current.copy(pinHash = pinHash, isParentalControlEnabled = true)
        return updateProfile(updated)
    }

    suspend fun removeParentalControlPin(): Int {
        val current = _currentProfile.value
            ?: throw SecurityException("Kein aktives Benutzerprofil vorhanden.")
        val updated = current.copy(pinHash = null, isParentalControlEnabled = false)
        return updateProfile(updated)
    }

    suspend fun verifyParentalControlPin(pin: String): Boolean {
        val current = _currentProfile.value ?: return false
        val storedHash = current.pinHash ?: return false
        return passwordHasher.verify(pin, storedHash)
    }

    suspend fun isParentalControlEnabled(): Boolean =
        _currentProfile.value?.isParentalControlEnabled == true

    suspend fun getFskRating(): FskRating {
        return _currentProfile.value?.fskRating
            ?: throw SecurityException("Kein aktives Benutzerprofil vorhanden.")
    }

    suspend fun deleteProfile() {
        val current = _currentProfile.value
            ?: throw SecurityException("Kein aktives Benutzerprofil vorhanden.")
        withContext(Dispatchers.IO) {
            userProfileDao.delete(current)
            _currentProfile.value = null
        }
    }
}

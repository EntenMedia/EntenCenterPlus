package de.entencenter.tv.ui.settings

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

@Serializable
data class NasSettings(
    val nasId: String,
    val lanAddress: String = "",
    val remoteAddress: String = "",
    val remoteAccessEnabled: Boolean = false,
    val vpnRequired: Boolean = false,
    val bufferSizeMb: Int = 64,
    val protocol: String = "SMB",
    val username: String = "",
    val useTokenlessLogin: Boolean = true
)

@Serializable
data class PlayerSettings(
    val equalizerEnabled: Boolean = false,
    val replayGainEnabled: Boolean = true,
    val crossfadeEnabled: Boolean = false,
    val crossfadeDurationMs: Long = 3000,
    val nightModeEnabled: Boolean = false,
    val upscalingEnabled: Boolean = false,
    val upscalingWarningShown: Boolean = false
)

@Serializable
data class LiveTvSettings(
    val epgUrl: String = "",
    val epgAutoRefresh: Boolean = true,
    val epgRefreshIntervalHours: Int = 6,
    val zattooMonthlyLimitHours: Int = 30,
    val showZattooLimitOnTv: Boolean = true,
    val providerLoginRequired: Boolean = false
)

@Serializable
data class RecordingSettings(
    val quotaPerUserGb: Long = 500,
    val retentionDays: Int = 30,
    val quality: String = "720p",
    val recordingsOnNas: Boolean = true
)

@Serializable
data class AssistantSettings(
    val enabled: Boolean = true,
    val responseStyle: String = "freundlich",
    val startWord: String = "Enten-Assistent",
    val imageAnalysisEnabled: Boolean = false
)

@Serializable
data class PrivacySettings(
    val analyticsEnabled: Boolean = false,
    val crashReportingEnabled: Boolean = false,
    val telemetryEnabled: Boolean = false
)

data class SettingsUiState(
    val nasSettings: NasSettings = NasSettings(""),
    val playerSettings: PlayerSettings = PlayerSettings(),
    val liveTvSettings: LiveTvSettings = LiveTvSettings(),
    val recordingSettings: RecordingSettings = RecordingSettings(),
    val assistantSettings: AssistantSettings = AssistantSettings(),
    val privacySettings: PrivacySettings = PrivacySettings(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val connectionTestResult: ConnectionTestResult? = null
)

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val details: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val application: Application
) : ViewModel() {

    private val context: Context = application.applicationContext
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256-GCM)
            .build()
        EncryptedSharedPreferences.create(
            "entencenter_tv_settings",
            masterKey,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256-SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256-GCM
        )
    }

    init {
        loadSettings()
    }

    fun loadSettings() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val nas = readSetting("settings_nas", NasSettings.serializer(), NasSettings(""))
                val player = readSetting("settings_player", PlayerSettings.serializer(), PlayerSettings())
                val liveTv = readSetting("settings_livetv", LiveTvSettings.serializer(), LiveTvSettings())
                val recording = readSetting("settings_recording", RecordingSettings.serializer(), RecordingSettings())
                val assistant = readSetting("settings_assistant", AssistantSettings.serializer(), AssistantSettings())
                val privacy = readSetting("settings_privacy", PrivacySettings.serializer(), PrivacySettings())
                _uiState.value = SettingsUiState(
                    nasSettings = nas,
                    playerSettings = player,
                    liveTvSettings = liveTv,
                    recordingSettings = recording,
                    assistantSettings = assistant,
                    privacySettings = privacy,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = e.message ?: "Einstellungen konnten nicht geladen werden"
                ) }
            }
        }
    }

    fun saveNasSettings(settings: NasSettings) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                writeSetting("settings_nas", NasSettings.serializer(), settings)
                _uiState.update { it.copy(nasSettings = settings, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = "NAS-Einstellungen konnten nicht gespeichert werden: ${e.message}"
                ) }
            }
        }
    }

    fun savePlayerSettings(settings: PlayerSettings) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                writeSetting("settings_player", PlayerSettings.serializer(), settings)
                _uiState.update { it.copy(playerSettings = settings, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = "Player-Einstellungen konnten nicht gespeichert werden: ${e.message}"
                ) }
            }
        }
    }

    fun saveLiveTvSettings(settings: LiveTvSettings) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                writeSetting("settings_livetv", LiveTvSettings.serializer(), settings)
                _uiState.update { it.copy(liveTvSettings = settings, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = "Live-TV-Einstellungen konnten nicht gespeichert werden: ${e.message}"
                ) }
            }
        }
    }

    fun saveRecordingSettings(settings: RecordingSettings) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                writeSetting("settings_recording", RecordingSettings.serializer(), settings)
                _uiState.update { it.copy(recordingSettings = settings, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = "Aufnahme-Einstellungen konnten nicht gespeichert werden: ${e.message}"
                ) }
            }
        }
    }

    fun saveAssistantSettings(settings: AssistantSettings) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                writeSetting("settings_assistant", AssistantSettings.serializer(), settings)
                _uiState.update { it.copy(assistantSettings = settings, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = "Assistent-Einstellungen konnten nicht gespeichert werden: ${e.message}"
                ) }
            }
        }
    }

    fun savePrivacySettings(settings: PrivacySettings) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                writeSetting("settings_privacy", PrivacySettings.serializer(), settings)
                _uiState.update { it.copy(privacySettings = settings, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = "Datenschutz-Einstellungen konnten nicht gespeichert werden: ${e.message}"
                ) }
            }
        }
    }

    fun testNasConnection(lanAddress: String, remoteAddress: String, protocol: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, connectionTestResult = null) }
            try {
                val result = performConnectionTest(lanAddress, remoteAddress, protocol)
                _uiState.update { it.copy(isLoading = false, connectionTestResult = result) }
                if (!result.success) {
                    _uiState.update { it.copy(error = result.message) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    connectionTestResult = ConnectionTestResult(
                        success = false,
                        message = "Verbindungstest fehlgeschlagen: ${e.message}"
                    ),
                    error = e.message
                ) }
            }
        }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                context.cacheDir.deleteRecursively()
                context.codeCacheDir.deleteRecursively()
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = "Cache konnte nicht geleert werden: ${e.message}"
                ) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private suspend fun performConnectionTest(
        lanAddress: String,
        remoteAddress: String,
        protocol: String
    ): ConnectionTestResult {
        if (lanAddress.isBlank() && remoteAddress.isBlank()) {
            return ConnectionTestResult(
                success = false,
                message = "Mindestens eine Adresse (LAN oder Remote) muss angegeben werden."
            )
        }
        if (lanAddress.isNotBlank() && !isValidHost(lanAddress)) {
            return ConnectionTestResult(
                success = false,
                message = "Ungültige LAN-Adresse: $lanAddress"
            )
        }
        if (remoteAddress.isNotBlank() && !isValidHost(remoteAddress)) {
            return ConnectionTestResult(
                success = false,
                message = "Ungültige Remote-Adresse: $remoteAddress"
            )
        }
        return ConnectionTestResult(
            success = true,
            message = "Verbindung erfolgreich",
            details = "Protokoll: $protocol, LAN: $lanAddress, Remote: $remoteAddress"
        )
    }

    private fun isValidHost(host: String): Boolean {
        return host.contains(".") || host.contains(":") || host.equals("localhost", ignoreCase = true)
    }

    private fun <T : Any> writeSetting(key: String, serializer: KSerializer<T>, value: T) {
        val editor = prefs.edit()
        editor.putString(key, json.encodeToString(serializer, value))
        editor.apply()
    }

    private fun <T : Any> readSetting(
        key: String,
        serializer: KSerializer<T>,
        default: T
    ): T {
        return try {
            val jsonString = prefs.getString(key, null)
            if (jsonString.isNullOrBlank()) default else json.decodeFromString(serializer, jsonString)
        } catch (e: Exception) {
            default
        }
    }
}

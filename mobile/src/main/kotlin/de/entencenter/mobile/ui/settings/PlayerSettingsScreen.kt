package de.entencenter.mobile.ui.settings

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.onCleared
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.entencenter.core.data.audio.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectAsState
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

class PlayerSettingsRepository(private val context: Context, private val json: Json = Json) {

    private val prefs: EncryptedSharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.Builder(
            "de.entencenter.mobile.player_settings",
            masterKey,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        ).build()
    }

    private const val equalizerSettingsKey = "equalizer_settings"
    private const val replayGainKey = "replay_gain_enabled"
    private const val replayGainPreampKey = "replay_gain_preamp"
    private const val crossfadeKey = "crossfade_enabled"
    private const val crossfadeDurationKey = "crossfade_duration_ms"
    private const val playbackSpeedKey = "playback_speed"
    private const val sleepTimerKey = "sleep_timer_minutes"
    private const val nightModeKey = "player_night_mode"
    private const val skipIntroKey = "skip_intro_enabled"
    private const val autoNextEpisodeKey = "auto_next_episode"
    private const val pipEnabledKey = "pip_enabled"
    private const val subtitleEnabledKey = "subtitle_enabled"
    private const val subtitleFontSizeKey = "subtitle_font_size_sp"
    private const val audioTrackLanguageKey = "preferred_audio_language"
    private const val subtitleLanguageKey = "preferred_subtitle_language"

    fun getEqualizerSettings(): EqualizerSettings {
        val jsonString = prefs.getString(equalizerSettingsKey, null)
        return jsonString?.let { json.decodeFromString(it) } ?: EqualizerSettings.default()
    }

    fun saveEqualizerSettings(settings: EqualizerSettings) {
        prefs.edit().putString(equalizerSettingsKey, json.encodeToString(settings)).apply()
    }

    fun isReplayGainEnabled(): Boolean = prefs.getBoolean(replayGainKey, false)
    fun setReplayGainEnabled(enabled: Boolean) = prefs.edit().putBoolean(replayGainKey, enabled).apply()

    fun getReplayGainPreamp(): Float = prefs.getFloat(replayGainPreampKey, 0f)
    fun setReplayGainPreamp(preamp: Float) = prefs.edit().putFloat(replayGainPreampKey, preamp).apply()

    fun isCrossfadeEnabled(): Boolean = prefs.getBoolean(crossfadeKey, false)
    fun setCrossfadeEnabled(enabled: Boolean) = prefs.edit().putBoolean(crossfadeKey, enabled).apply()

    fun getCrossfadeDurationMs(): Int = prefs.getInt(crossfadeDurationKey, 2000)
    fun setCrossfadeDurationMs(durationMs: Int) = prefs.edit().putInt(crossfadeDurationKey, durationMs).apply()

    fun getPlaybackSpeed(): Float = prefs.getFloat(playbackSpeedKey, 1f)
    fun setPlaybackSpeed(speed: Float) = prefs.edit().putFloat(playbackSpeedKey, speed).apply()

    fun getSleepTimerMinutes(): Int = prefs.getInt(sleepTimerKey, 0)
    fun setSleepTimerMinutes(minutes: Int) = prefs.edit().putInt(sleepTimerKey, minutes).apply()

    fun isNightModeEnabled(): Boolean = prefs.getBoolean(nightModeKey, false)
    fun setNightModeEnabled(enabled: Boolean) = prefs.edit().putBoolean(nightModeKey, enabled).apply()

    fun isSkipIntroEnabled(): Boolean = prefs.getBoolean(skipIntroKey, false)
    fun setSkipIntroEnabled(enabled: Boolean) = prefs.edit().putBoolean(skipIntroKey, enabled).apply()

    fun isAutoNextEpisodeEnabled(): Boolean = prefs.getBoolean(autoNextEpisodeKey, true)
    fun setAutoNextEpisodeEnabled(enabled: Boolean) = prefs.edit().putBoolean(autoNextEpisodeKey, enabled).apply()

    fun isPipEnabled(): Boolean = prefs.getBoolean(pipEnabledKey, true)
    fun setPipEnabled(enabled: Boolean) = prefs.edit().putBoolean(pipEnabledKey, enabled).apply()

    fun isSubtitleEnabled(): Boolean = prefs.getBoolean(subtitleEnabledKey, true)
    fun setSubtitleEnabled(enabled: Boolean) = prefs.edit().putBoolean(subtitleEnabledKey, enabled).apply()

    fun getSubtitleFontSizeSp(): Float = prefs.getFloat(subtitleFontSizeKey, 16f)
    fun setSubtitleFontSizeSp(size: Float) = prefs.edit().putFloat(subtitleFontSizeKey, size).apply()

    fun getPreferredAudioLanguage(): String = prefs.getString(audioTrackLanguageKey, "de") ?: "de"
    fun setPreferredAudioLanguage(language: String) = prefs.edit().putString(audioTrackLanguageKey, language).apply()

    fun getPreferredSubtitleLanguage(): String = prefs.getString(subtitleLanguageKey, "de") ?: "de"
    fun setPreferredSubtitleLanguage(language: String) = prefs.edit().putString(subtitleLanguageKey, language).apply()

    fun clearAll() = prefs.edit().clear().apply()
}

class PlayerSettingsViewModel(
    application: Application,
    private val repository: PlayerSettingsRepository
) : AndroidViewModel(application) {

    private val _equalizerSettings = MutableStateFlow(repository.getEqualizerSettings())
    val equalizerSettings: StateFlow<EqualizerSettings> = _equalizerSettings.asStateFlow()

    private val _replayGainEnabled = MutableStateFlow(repository.isReplayGainEnabled())
    val replayGainEnabled: StateFlow<Boolean> = _replayGainEnabled.asStateFlow()

    private val _replayGainPreamp = MutableStateFlow(repository.getReplayGainPreamp())
    val replayGainPreamp: StateFlow<Float> = _replayGainPreamp.asStateFlow()

    private val _crossfadeEnabled = MutableStateFlow(repository.isCrossfadeEnabled())
    val crossfadeEnabled: StateFlow<Boolean> = _crossfadeEnabled.asStateFlow()

    private val _crossfadeDuration = MutableStateFlow(repository.getCrossfadeDurationMs())
    val crossfadeDuration: StateFlow<Int> = _crossfadeDuration.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(repository.getPlaybackSpeed())
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _sleepTimerMinutes = MutableStateFlow(repository.getSleepTimerMinutes())
    val sleepTimerMinutes: StateFlow<Int> = _sleepTimerMinutes.asStateFlow()

    private val _nightModeEnabled = MutableStateFlow(repository.isNightModeEnabled())
    val nightModeEnabled: StateFlow<Boolean> = _nightModeEnabled.asStateFlow()

    private val _skipIntroEnabled = MutableStateFlow(repository.isSkipIntroEnabled())
    val skipIntroEnabled: StateFlow<Boolean> = _skipIntroEnabled.asStateFlow()

    private val _autoNextEpisode = MutableStateFlow(repository.isAutoNextEpisodeEnabled())
    val autoNextEpisode: StateFlow<Boolean> = _autoNextEpisode.asStateFlow()

    private val _pipEnabled = MutableStateFlow(repository.isPipEnabled())
    val pipEnabled: StateFlow<Boolean> = _pipEnabled.asStateFlow()

    private val _subtitleEnabled = MutableStateFlow(repository.isSubtitleEnabled())
    val subtitleEnabled: StateFlow<Boolean> = _subtitleEnabled.asStateFlow()

    private val _subtitleFontSize = MutableStateFlow(repository.getSubtitleFontSizeSp())
    val subtitleFontSize: StateFlow<Float> = _subtitleFontSize.asStateFlow()

    private val _preferredAudioLanguage = MutableStateFlow(repository.getPreferredAudioLanguage())
    val preferredAudioLanguage: StateFlow<String> = _preferredAudioLanguage.asStateFlow()

    private val _preferredSubtitleLanguage = MutableStateFlow(repository.getPreferredSubtitleLanguage())
    val preferredSubtitleLanguage: StateFlow<String> = _preferredSubtitleLanguage.asStateFlow()

    fun saveEqualizerSettings(settings: EqualizerSettings) {
        repository.saveEqualizerSettings(settings)
        _equalizerSettings.value = settings
    }

    fun toggleReplayGain(enabled: Boolean) {
        repository.setReplayGainEnabled(enabled)
        _replayGainEnabled.value = enabled
    }

    fun setReplayGainPreamp(preamp: Float) {
        repository.setReplayGainPreamp(preamp)
        _replayGainPreamp.value = preamp
    }

    fun toggleCrossfade(enabled: Boolean) {
        repository.setCrossfadeEnabled(enabled)
        _crossfadeEnabled.value = enabled
    }

    fun setCrossfadeDuration(durationMs: Int) {
        repository.setCrossfadeDurationMs(durationMs)
        _crossfadeDuration.value = durationMs
    }

    fun setPlaybackSpeed(speed: Float) {
        repository.setPlaybackSpeed(speed)
        _playbackSpeed.value = speed
    }

    fun setSleepTimerMinutes(minutes: Int) {
        repository.setSleepTimerMinutes(minutes)
        _sleepTimerMinutes.value = minutes
    }

    fun toggleNightMode(enabled: Boolean) {
        repository.setNightModeEnabled(enabled)
        _nightModeEnabled.value = enabled
    }

    fun toggleSkipIntro(enabled: Boolean) {
        repository.setSkipIntroEnabled(enabled)
        _skipIntroEnabled.value = enabled
    }

    fun toggleAutoNextEpisode(enabled: Boolean) {
        repository.setAutoNextEpisodeEnabled(enabled)
        _autoNextEpisode.value = enabled
    }

    fun togglePip(enabled: Boolean) {
        repository.setPipEnabled(enabled)
        _pipEnabled.value = enabled
    }

    fun toggleSubtitle(enabled: Boolean) {
        repository.setSubtitleEnabled(enabled)
        _subtitleEnabled.value = enabled
    }

    fun setSubtitleFontSize(size: Float) {
        repository.setSubtitleFontSizeSp(size)
        _subtitleFontSize.value = size
    }

    fun setPreferredAudioLanguage(language: String) {
        repository.setPreferredAudioLanguage(language)
        _preferredAudioLanguage.value = language
    }

    fun setPreferredSubtitleLanguage(language: String) {
        repository.setPreferredSubtitleLanguage(language)
        _preferredSubtitleLanguage.value = language
    }

    class Factory(private val application: Application, private val repository: PlayerSettingsRepository) :
        ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlayerSettingsViewModel(application, repository) as T
        }
    }
}

@Composable
fun PlayerSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: PlayerSettingsViewModel = viewModel(
        factory = PlayerSettingsViewModel.Factory(
            application = (LocalContext.current.applicationContext as Application),
            repository = PlayerSettingsRepository(LocalContext.current)
        )
    )
) {
    val eqSettings by viewModel.equalizerSettings.collectAsState()
    val replayGainEnabled by viewModel.replayGainEnabled.collectAsState()
    val replayGainPreamp by viewModel.replayGainPreamp.collectAsState()
    val crossfadeEnabled by viewModel.crossfadeEnabled.collectAsState()
    val crossfadeDuration by viewModel.crossfadeDuration.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()
    val sleepTimerMinutes by viewModel.sleepTimerMinutes.collectAsState()
    val nightModeEnabled by viewModel.nightModeEnabled.collectAsState()
    val skipIntroEnabled by viewModel.skipIntroEnabled.collectAsState()
    val autoNextEpisode by viewModel.autoNextEpisode.collectAsState()
    val pipEnabled by viewModel.pipEnabled.collectAsState()
    val subtitleEnabled by viewModel.subtitleEnabled.collectAsState()
    val subtitleFontSize by viewModel.subtitleFontSize.collectAsState()
    val preferredAudioLanguage by viewModel.preferredAudioLanguage.collectAsState()
    val preferredSubtitleLanguage by viewModel.preferredSubtitleLanguage.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Player-Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.padding(paddingValues),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                SectionHeader(text = "Equalizer")
            }

            items(EqualizerPreset.values(), key = { it.name }) { preset ->
                ListItem(
                    headlineContent = {
                        Text(text = preset.displayName, style = MaterialTheme.typography.titleMedium)
                    },
                    supportingContent = {
                        Text(text = preset.description, style = MaterialTheme.typography.bodyMedium)
                    },
                    leadingContent = {
                        RadioButton(
                            selected = eqSettings.activePreset == preset,
                            onClick = {
                                viewModel.saveEqualizerSettings(
                                    eqSettings.copy(activePreset = preset)
                                )
                            }
                        )
                    }
                )
            }

            item {
                SectionHeader(text = "Equalizer-Bänder")
            }

            items(eqSettings.bands, key = { it.band }) { band ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "${band.frequencyHz / 1000} kHz", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = band.gainDb,
                        onValueChange = { newGain ->
                            viewModel.saveEqualizerSettings(
                                eqSettings.copy(
                                    bands = eqSettings.bands.map { b ->
                                        if (b.band == band.band) b.copy(gainDb = newGain) else b
                                    }
                                )
                            )
                        },
                        valueRange = -12f..12f,
                        steps = 24
                    )
                    Text(text = String.format(Locale.GERMAN, "%.1f dB", band.gainDb), style = MaterialTheme.typography.bodyMedium)
                }
            }

            item {
                Divider(modifier = Modifier.padding(vertical = 16.dp))
            }

            item {
                SectionHeader(text = "Wiedergabe")
            }

            item {
                SwitchRow(
                    checked = replayGainEnabled,
                    onCheckedChange = { viewModel.toggleReplayGain(it) },
                    title = "ReplayGain",
                    description = "Lautstärkeangleichung zwischen Titeln"
                )
            }

            if (replayGainEnabled) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Preamp", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = replayGainPreamp,
                            onValueChange = { viewModel.setReplayGainPreamp(it) },
                            valueRange = -20f..20f,
                            steps = 40
                        )
                        Text(text = String.format(Locale.GERMAN, "%.1f dB", replayGainPreamp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                SwitchRow(
                    checked = crossfadeEnabled,
                    onCheckedChange = { viewModel.toggleCrossfade(it) },
                    title = "Crossfade",
                    description = "Übergang zwischen Titeln verblenden"
                )
            }

            if (crossfadeEnabled) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Dauer", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = crossfadeDuration.toFloat(),
                            onValueChange = { viewModel.setCrossfadeDuration(it.toInt()) },
                            valueRange = 0f..5000f,
                            steps = 50
                        )
                        Text(text = "${crossfadeDuration / 1000} s", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Wiedergabegeschwindigkeit", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = playbackSpeed,
                        onValueChange = { viewModel.setPlaybackSpeed(it) },
                        valueRange = 0.5f..

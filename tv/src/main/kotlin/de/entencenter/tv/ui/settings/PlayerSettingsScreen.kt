package de.entencenter.tv.ui.settings

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Text as TvText
import de.entencenter.core.data.audio.EqualizerSettings
import de.entencenter.tv.ui.player.EqualizerDialog
import de.entencenter.tv.ui.player.component.OverscanSafeContainer
import kotlinx.coroutines.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

private const val PREFS_NAME = "entencenter_player_settings"
private const val KEY_EQUALIZER_ENABLED = "player_equalizer_enabled"
private const val KEY_NIGHT_MODE = "player_night_mode"
private const val KEY_UPSCALING_ENABLED = "player_upscaling_enabled"

class PlayerSettingsViewModel(private val applicationContext: Context) : ViewModel() {

    private val prefs: SharedPreferences =
        applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _equalizerEnabled = MutableStateFlow(prefs.getBoolean(KEY_EQUALIZER_ENABLED, false))
    val equalizerEnabled: StateFlow<Boolean> =
        _equalizerEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _nightMode = MutableStateFlow(prefs.getBoolean(KEY_NIGHT_MODE, false))
    val nightMode: StateFlow<Boolean> =
        _nightMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _upscalingEnabled = MutableStateFlow(prefs.getBoolean(KEY_UPSCALING_ENABLED, false))
    val upscalingEnabled: StateFlow<Boolean> =
        _upscalingEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _deviceCapableForUpscaling =
        MutableStateFlow(PlayerSettingsViewModel.isDeviceCapableForUpscaling(applicationContext))
    val deviceCapableForUpscaling: StateFlow<Boolean> =
        _deviceCapableForUpscaling.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun toggleEqualizer() {
        val newValue = !_equalizerEnabled.value
        _equalizerEnabled.value = newValue
        prefs.edit().putBoolean(KEY_EQUALIZER_ENABLED, newValue).apply()
    }

    fun setNightMode(enabled: Boolean) {
        _nightMode.value = enabled
        prefs.edit().putBoolean(KEY_NIGHT_MODE, enabled).apply()
    }

    fun setUpscalingEnabled(enabled: Boolean) {
        if (!_deviceCapableForUpscaling.value) return
        _upscalingEnabled.value = enabled
        prefs.edit().putBoolean(KEY_UPSCALING_ENABLED, enabled).apply()
    }

    fun initialEqualizerSettings(): EqualizerSettings {
        return EqualizerSettings.defaultSettings()
    }

    companion object {
        fun isDeviceCapableForUpscaling(context: Context): Boolean {
            val activityManager =
                context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)
            val totalRamGb = memoryInfo.totalMem / (1024f * 1024f * 1024f)
            val cores = Runtime.availableProcessors()
            return totalRamGb >= 2.0f && cores >= 4
        }
    }
}

@Composable
fun PlayerSettingsScreen(
    onNavigateBack: () -> Unit = {}
) {
    val viewModel: PlayerSettingsViewModel = viewModel {
        PlayerSettingsViewModel(LocalContext.current.applicationContext)
    }

    val equalizerEnabled by viewModel.equalizerEnabled.collectAsState()
    val nightMode by viewModel.nightMode.collectAsState()
    val upscalingEnabled by viewModel.upscalingEnabled.collectAsState()
    val deviceCapableForUpscaling by viewModel.deviceCapableForUpscaling.collectAsState(false)

    var equalizerDialogOpen by remember { mutableStateOf(false) }
    var equalizerSettings by remember { mutableStateOf(viewModel.initialEqualizerSettings()) }

    OverscanSafeContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            TvText(
                text = "Player-Einstellungen",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Equalizer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.toggleEqualizer() }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvText(
                    text = "Equalizer",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.weight(1f))
                TvText(
                    text = if (equalizerEnabled) "Aktiviert" else "Deaktiviert",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = {
                        equalizerSettings = viewModel.initialEqualizerSettings()
                        equalizerDialogOpen = true
                    }
                ) {
                    Icon(
                        imageVector = androidx.compose.material3.Icons.Default.Tune,
                        contentDescription = "Equalizer konfigurieren"
                    )
                }
            }
            Divider()

            // Nachtmodus
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvText(
                    text = "Nachtmodus",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.weight(1f))
                Switch(
                    checked = nightMode,
                    onCheckedChange = { viewModel.setNightMode(it) }
                )
            }
            Divider()

            // Upscaling / Bildverbesserung
            if (deviceCapableForUpscaling) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvText(
                        text = "Bildverbesserung (Upscaling)",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Switch(
                        checked = upscalingEnabled,
                        onCheckedChange = { viewModel.setUpscalingEnabled(it) },
                        enabled = deviceCapableForUpscaling
                    )
                }
                TvText(
                    text = "Standardmäßig aus. Nur auf leistungsstarken Geräten verfügbar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvText(
                        text = "Bildverbesserung (Upscaling)",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Switch(
                        checked = false,
                        onCheckedChange = {},
                        enabled = false
                    )
                }
                TvText(
                    text = "Nicht verfügbar: Dieses Gerät verfügt nicht über ausreichend Ressourcen für Upscaling.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            TvText(
                text = "Hinweis: Upscaling und Bildverbesserung werden nur angewendet, wenn die Hardware-Decoding-Leistung es zulässt. Der Schalter ist standardmäßig aus.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (equalizerDialogOpen) {
            EqualizerDialog(
                onDismissRequest = { equalizerDialogOpen = false },
                initialSettings = equalizerSettings,
                onSettingsChanged = { updatedSettings ->
                    equalizerSettings = updatedSettings
                }
            )
        }
    }
}

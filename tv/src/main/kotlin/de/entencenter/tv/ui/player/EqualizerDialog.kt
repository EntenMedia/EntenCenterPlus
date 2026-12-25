package de.entencenter.tv.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.focus.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.audio.EqualizerSettings
import de.entencenter.core.data.audio.EqualizerPreset

@Composable
fun EqualizerDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    settings: EqualizerSettings,
    onSettingsChange: (EqualizerSettings) -> Unit
) {
    if (!show) return

    val bandNames = listOf("60 Hz", "150 Hz", "400 Hz", "1 kHz", "2,5 kHz", "6 kHz", "14 kHz")

    val initialLevels = settings.bandLevels.toMutableList()
    while (initialLevels.size < 7) {
        initialLevels.add(0f)
    }

    var bandLevels by remember { mutableStateOf(initialLevels) }
    var preset by remember { mutableStateOf(settings.preset) }
    var enabled by remember { mutableStateOf(settings.enabled) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC000000))
                .clickable { onDismiss() }
        )

        Card(
            modifier = Modifier
                .width(520.dp)
                .padding(16.dp)
                .focusable()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Equalizer",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = 20.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Aktiviert", modifier = Modifier.weight(1f))
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            enabled = checked
                            onSettingsChange(settings.copy(enabled = checked))
                        }
                    )
                }

                Text(text = "Voreinstellung", modifier = Modifier.padding(bottom = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    presets.forEach { presetItem ->
                        PresetChip(
                            selected = preset == presetItem,
                            onClick = {
                                preset = presetItem
                                onSettingsChange(settings.copy(preset = presetItem))
                            },
                            label = presetItem.name
                        )
                    }
                }

                bandNames.forEachIndexed { index, name ->
                    val currentLevel = bandLevels.getOrElse(index) { 0f }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .focusable(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            modifier = Modifier.width(72.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = currentLevel,
                            onValueChange = { value ->
                                val newLevels = bandLevels.toMutableList()
                                newLevels[index] = value
                                bandLevels = newLevels
                                onSettingsChange(settings.copy(bandLevels = newLevels))
                            },
                            valueRange = -12f..12f,
                            steps = 24,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                        Text(
                            text = "${currentLevel.toInt()} dB",
                            modifier = Modifier.width(40.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(onClick = { onDismiss() }) {
                        Text(text = "Abbrechen")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { onDismiss() }) {
                        Text(text = "Übernehmen")
                    }
                }
            }
        }
    }
}

private val presets = listOf(
    EqualizerPreset.Flat,
    EqualizerPreset.BassBoost,
    EqualizerPreset.Vocal,
    EqualizerPreset.TrebleBoost,
    EqualizerPreset.Custom
)

@Composable
private fun PresetChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String
) {
    Box(
        modifier = Modifier
            .clickable { onClick() }
            .focusable()
            .padding(horizontal = 4.dp)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp)
            )
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

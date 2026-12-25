package de.entencenter.mobile.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.audio.EqualizerSettings

private val EqualizerPresets = listOf(
    "Normal",
    "Bass Boost",
    "Classical",
    "Dance",
    "Flat",
    "Rock",
    "Vocal"
)

private val BandFrequencies = listOf(
    "60 Hz",
    "150 Hz",
    "400 Hz",
    "1 kHz",
    "2,4 kHz",
    "6 kHz",
    "15 kHz"
)

@Composable
fun EqualizerBottomSheet(
    settings: EqualizerSettings,
    onSettingsChange: (EqualizerSettings) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bandValues = remember(settings) {
        settings.bandGains.toMutableList()
    }
    var preset by remember { mutableStateOf(settings.preset) }
    var enabled by remember { mutableStateOf(settings.enabled) }

    Column(
        modifier = modifier
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
    ) {
        Text(
            text = "Equalizer",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(
                checked = enabled,
                onCheckedChange = { newValue ->
                    enabled = newValue
                    onSettingsChange(settings.copy(enabled = newValue))
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Aktiviert",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Divider()

        Text(
            text = "Voreinstellung",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
        )
        LazyColumn(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
            items(EqualizerPresets) { presetName ->
                val isSelected = presetName == preset
                Button(
                    onClick = {
                        preset = presetName
                        onSettingsChange(settings.copy(preset = presetName, enabled = true))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Text(presetName, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Divider()

        Text(
            text = "Klangbänder",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
        )

        bandValues.forEachIndexed { index, currentValue ->
            val frequency = BandFrequencies.getOrElse(index) { "${index + 1} kHz" }
            var value by remember { mutableStateOf(currentValue) }
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = frequency,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatDb(value)} dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Slider(
                    value = value,
                    onValueChange = { newValue ->
                        value = newValue
                        bandValues[index] = newValue
                        onSettingsChange(
                            settings.copy(
                                enabled = true,
                                bandGains = bandValues.toList(),
                                preset = "Benutzerdefiniert"
                            )
                        )
                    },
                    valueRange = -12f..12f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        thumbColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = {
                    bandValues.clear()
                    bandValues.addAll(List(7) { 0f })
                    preset = "Normal"
                    enabled = false
                    onSettingsChange(
                        settings.copy(
                            enabled = false,
                            preset = "Normal",
                            bandGains = List(7) { 0f }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Zurücksetzen")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Text("Schließen")
            }
        }
    }
}

private fun formatDb(value: Float): String = java.lang.String.format("%+0.1f", value)

package de.entencenter.mobile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.repository.EntenCenterRepository

@Composable
fun SettingsScreen(
    repository: EntenCenterRepository,
    onMessage: (String) -> Unit
) {
    val profiles by repository.profiles.collectAsState()
    val activeProfileId by repository.activeProfileId.collectAsState()
    val settings by repository.settings.collectAsState()

    var showProfileDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Profile & Einstellungen", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Benutzerprofile (FSK)", style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = { showProfileDialog = true },
                    modifier = Modifier.testTag("add_profile_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Neu")
                }
            }
        }

        items(profiles, key = { it.id }) { profile ->
            val selected = profile.id == activeProfileId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        repository.selectProfile(profile.id)
                        onMessage("Profil gewechselt: ${profile.name}")
                    },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            profile.fskRating.displayName + if (profile.isAdmin) " · Admin" else "",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (selected) {
                        Icon(Icons.Default.Check, contentDescription = "Aktiv")
                    }
                }
            }
        }

        item {
            Text("Anzeige & Wiedergabe", style = MaterialTheme.typography.titleLarge)
        }

        item {
            SettingSwitchCard(
                title = "Dunkles Design (Nachtmodus)",
                subtitle = "Optimiert für Wohnzimmer und OLED-Displays",
                checked = settings.darkMode,
                onCheckedChange = { checked -> repository.updateSettings { it.copy(darkMode = checked) } }
            )
        }

        item {
            SettingSwitchCard(
                title = "Datensparmodus",
                subtitle = "Reduziert Streaming-Bitrate im Mobilfunknetz",
                checked = settings.dataSaver,
                onCheckedChange = { checked -> repository.updateSettings { it.copy(dataSaver = checked) } }
            )
        }

        item {
            SettingSwitchCard(
                title = "Ausgeblendete Live-TV-Sender anzeigen",
                subtitle = "Versteckte Sender vorübergehend einblenden",
                checked = settings.showHiddenChannels,
                onCheckedChange = { checked -> repository.updateSettings { it.copy(showHiddenChannels = checked) } }
            )
        }

        item {
            SettingSwitchCard(
                title = "Upscaling & Bildverbesserung",
                subtitle = "Kann auf älteren Geräten mehr Akku und Leistung benötigen",
                checked = settings.upscalingEnabled,
                onCheckedChange = { checked -> repository.updateSettings { it.copy(upscalingEnabled = checked) } }
            )
        }

        item {
            Text("Audio", style = MaterialTheme.typography.titleLarge)
        }

        item {
            SettingSwitchCard(
                title = "7-Band-Equalizer",
                subtitle = "Klangprofil individuell anpassen",
                checked = settings.equalizerEnabled,
                onCheckedChange = { checked -> repository.updateSettings { it.copy(equalizerEnabled = checked) } }
            )
        }

        item {
            SettingSwitchCard(
                title = "ReplayGain & Crossfade",
                subtitle = "Einheitliche Lautstärke und weiche Übergänge",
                checked = settings.replayGainEnabled,
                onCheckedChange = { checked ->
                    repository.updateSettings { it.copy(replayGainEnabled = checked, crossfadeEnabled = checked) }
                }
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Zwischenspeicher", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${settings.cacheSizeMb} MB belegt",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = {
                        repository.clearCache()
                        onMessage("Zwischenspeicher geleert")
                    }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null)
                        Text("Leeren")
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf("") }
        var rating by remember { mutableStateOf(FskRating.FSK_12) }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Neues Profil erstellen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profilname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Altersfreigabe", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FskRating.entries) { fsk ->
                            FilterChip(
                                selected = rating == fsk,
                                onClick = { rating = fsk },
                                label = { Text("FSK ${fsk.ageLimit}") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    repository.addProfile(name.ifBlank { "Familie" }, rating)
                    showProfileDialog = false
                    onMessage("Profil erstellt")
                }) {
                    Text("Erstellen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun SettingSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

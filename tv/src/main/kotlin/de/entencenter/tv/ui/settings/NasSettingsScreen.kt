package de.entencenter.tv.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.weight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import de.entencenter.tv.ui.player.component.OverscanSafeContainer

data class NasSettings(
    val nasId: String = "",
    val nasName: String = "",
    val lanAddress: String = "",
    val remoteAddress: String = "",
    val remoteAccessEnabled: Boolean = false,
    val bufferSizeMb: Int = 64
)

enum class ConnectionState {
    Idle, Testing, Success, Failure
}

@OptIn(ExperimentalTvMaterialApi::class)
@Composable
fun NasSettingsScreen(
    settings: NasSettings,
    onSettingsChanged: (NasSettings) -> Unit,
    onSelectNas: () -> Unit,
    onTestConnection: () -> Unit,
    onSave: (NasSettings) -> Unit,
    onNavigateBack: () -> Unit,
    connectionState: ConnectionState = ConnectionState.Idle,
    errorMessage: String? = null
) {
    OverscanSafeContainer {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(text = "NAS-Einstellungen") },
                    navigationIcon = {
                        Button(onClick = onNavigateBack) {
                            Text(text = "Zurück")
                        }
                    }
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                item {
                    if (settings.nasName.isNotBlank()) {
                        Text(
                            text = settings.nasName,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    Button(
                        onClick = onSelectNas,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Text(text = "NAS auswählen")
                    }
                }

                item {
                    Text(
                        text = "Netzwerkadressen",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
                    )
                }

                item {
                    TextField(
                        value = settings.lanAddress,
                        onValueChange = { onSettingsChanged(settings.copy(lanAddress = it)) },
                        label = { Text(text = "LAN-Adresse (Heimnetz)") },
                        placeholder = { Text(text = "z. B. 192.168.1.100") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    TextField(
                        value = settings.remoteAddress,
                        onValueChange = { onSettingsChanged(settings.copy(remoteAddress = it)) },
                        label = { Text(text = "Remote-Adresse (Fernzugriff)") },
                        placeholder = { Text(text = "z. B. nas.example.com oder DynDNS") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fernzugriff erlauben",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.remoteAccessEnabled,
                            onCheckedChange = { onSettingsChanged(settings.copy(remoteAccessEnabled = it)) }
                        )
                    }
                }

                if (settings.remoteAccessEnabled) {
                    item {
                        Text(
                            text = "Hinweis: SMB/FTP niemals direkt ins Internet freigeben. Nutzen Sie VPN, MyFRITZ! oder HTTPS mit TLS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    }
                }

                item {
                    Text(
                        text = "Puffer",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
                    )
                }

                item {
                    Slider(
                        value = settings.bufferSizeMb.toFloat(),
                        onValueChange = { onSettingsChanged(settings.copy(bufferSizeMb = it.toInt())) },
                        valueRange = 16f..512f,
                        steps = 31,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Puffergröße: ${settings.bufferSizeMb} MB",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Button(
                        onClick = onTestConnection,
                        enabled = connectionState != ConnectionState.Testing,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                    ) {
                        if (connectionState == ConnectionState.Testing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        } else {
                            Text(text = "Verbindung testen")
                        }
                    }
                }

                item {
                    Button(
                        onClick = { onSave(settings) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Text(text = "Speichern")
                    }
                }

                errorMessage?.let {
                    item {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

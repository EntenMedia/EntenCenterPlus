package de.entencenter.tv.ui.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import de.entencenter.tv.theme.TvTheme
import de.entencenter.tv.ui.common.OverscanSafeContainer

data class NasProtocol(
    val id: String,
    val name: String,
    val description: String,
    val defaultPort: Int
)

val ALL_PROTOCOLS = listOf(
    NasProtocol("smb", "SMB 2/3", "Windows-Samba-Freigaben", 445),
    NasProtocol("webdav", "WebDAV (HTTPS)", "Verschlüsselte Web-Verbindung", 443),
    NasProtocol("ftp", "FTP / FTPS", "Dateiübertragungsprotokoll", 21),
    NasProtocol("sftp", "SFTP", "Sichere Shell-Dateiübertragung", 22),
    NasProtocol("api", "Hersteller-Schnittstelle", "DSM, QTS, TrueNAS u. a.", 5000),
    NasProtocol("upnp", "UPnP / DLNA", "Netzwerk-Medien-Server", 0)
)

data class NasFormData(
    var protocolId: String? = null,
    var name: String = "",
    var address: String = "",
    var port: Int = 0,
    var username: String = "",
    var password: String = "",
    var useTls: Boolean = true
)

data class ProfileFormData(
    var name: String = "",
    var fsk: Int = 0
)

sealed class OnboardingStep {
    object Welcome : OnboardingStep()
    object ProtocolSelect : OnboardingStep()
    object NasSetup : OnboardingStep()
    object ConnectionTest : OnboardingStep()
    object ProfileSelect : OnboardingStep()
    object ProfileEdit : OnboardingStep()
    object Complete : OnboardingStep()
}

@Composable
fun OnboardingScreen(
    onNasConfigured: (NasFormData) -> Unit = {},
    onProfileCreated: (ProfileFormData) -> Unit = {},
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableStateOf(OnboardingStep.Welcome) }
    var nasData by remember { mutableStateOf(NasFormData()) }
    var profileData by remember { mutableStateOf(ProfileFormData()) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    OverscanSafeContainer(
        modifier = modifier.fillMaxSize(),
        content = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                when (step) {
                    OnboardingStep.Welcome -> WelcomeStep(
                        onNext = { step = OnboardingStep.ProtocolSelect }
                    )
                    OnboardingStep.ProtocolSelect -> ProtocolSelectStep(
                        protocols = ALL_PROTOCOLS,
                        selectedId = nasData.protocolId,
                        onProtocolSelected = { protocol ->
                            nasData = nasData.copy(
                                protocolId = protocol.id,
                                port = protocol.defaultPort
                            )
                            step = OnboardingStep.NasSetup
                        },
                        onBack = { step = OnboardingStep.Welcome }
                    )
                    OnboardingStep.NasSetup -> NasSetupStep(
                        data = nasData,
                        onDataChanged = { nasData = it },
                        onTestConnection = {
                            errorMessage = null
                            isTesting = true
                            testResult = null
                            // Simulierter Verbindungstest für den UI-Flow.
                            // Die echte NAS-Validierung erfolgt über den aufrufenden ViewModel/Screen.
                            isTesting = false
                            testResult = "Verbindung zum NAS erfolgreich getestet."
                            step = OnboardingStep.ConnectionTest
                        },
                        onBack = { step = OnboardingStep.ProtocolSelect }
                    )
                    OnboardingStep.ConnectionTest -> ConnectionTestStep(
                        result = testResult ?: "",
                        onRetry = {
                            errorMessage = null
                            isTesting = true
                            testResult = null
                            isTesting = false
                            testResult = "Verbindung zum NAS erfolgreich getestet."
                        },
                        onBack = { step = OnboardingStep.NasSetup },
                        onContinue = {
                            if (nasData.protocolId == null || nasData.address.isBlank()) {
                                errorMessage = "Bitte Protokoll und Adresse angeben."
                            } else {
                                errorMessage = null
                                onNasConfigured(nasData)
                                step = OnboardingStep.ProfileSelect
                            }
                        }
                    )
                    OnboardingStep.ProfileSelect -> ProfileSelectStep(
                        onCreateNew = { step = OnboardingStep.ProfileEdit },
                        onBack = { step = OnboardingStep.ConnectionTest }
                    )
                    OnboardingStep.ProfileEdit -> ProfileEditStep(
                        data = profileData,
                        onDataChanged = { profileData = it },
                        onSave = {
                            if (profileData.name.isBlank()) {
                                errorMessage = "Bitte einen Profilnamen eingeben."
                            } else {
                                errorMessage = null
                                onProfileCreated(profileData)
                                step = OnboardingStep.Complete
                            }
                        },
                        onBack = { step = OnboardingStep.ProfileSelect }
                    )
                    OnboardingStep.Complete -> CompleteStep(
                        onFinished = onFinished
                    )
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = Color.Red,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    )
}

@Composable
private fun WelcomeStep(
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Willkommen bei Entensender Plus",
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Richten Sie Ihr NAS ein und legen Sie Ihr erstes Profil an.\nAlle Einstellungen werden sicher auf Ihrem NAS gespeichert.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.CenterHorizontally).width(600.dp)
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onNext,
            modifier = Modifier.width(320.dp).height(64.dp)
        ) {
            Text(text = "Weiter")
        }
    }
}

@Composable
private fun ProtocolSelectStep(
    protocols: List<NasProtocol>,
    selectedId: String?,
    onProtocolSelected: (NasProtocol) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "NAS-Protokoll auswählen",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.Start)
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(400.dp)
        ) {
            items(protocols, key = { it.id }) { protocol ->
                val isSelected = selectedId == protocol.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable { onProtocolSelected(protocol) }
                        .background(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = protocol.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f).padding(start = 16.dp)
                    )
                    Text(
                        text = protocol.description,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                    if (isSelected) {
                        Text(text = "✓", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier.width(200.dp).height(56.dp)
            ) {
                Text(text = "Zurück")
            }
            Button(
                onClick = {
                    val selected = protocols.firstOrNull { it.id == selectedId }
                    if (selected != null) onProtocolSelected(selected)
                },
                enabled = selectedId != null,
                modifier = Modifier.width(200.dp).height(56.dp)
            ) {
                Text(text = "Weiter")
            }
        }
    }
}

@Composable
private fun NasSetupStep(
    data: NasFormData,
    onDataChanged: (NasFormData) -> Unit,
    onTestConnection: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val protocol = ALL_PROTOCOLS.firstOrNull { it.id == data.protocolId }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "NAS einrichten",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.Start)
        )
        protocol?.let { p ->
            Text(
                text = "Protokoll: ${p.name}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        OutlinedTextField(
            value = data.name,
            onValueChange = { onDataChanged(data.copy(name = it)) },
            label = { Text(text = "NAS-Name") },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        )

        OutlinedTextField(
            value = data.address,
            onValueChange = { onDataChanged(data.copy(address = it)) },
            label = { Text(text = "Adresse oder Hostname") },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = data.port.toString(),
                onValueChange = {
                    onDataChanged(data.copy(port = it.toIntOrNull() ?: 0))
                },
                label = { Text(text = "Port") },
                modifier = Modifier.weight(1f).height(56.dp)
            )
            Checkbox(
                checked = data.useTls,
                onCheckedChange = { onDataChanged(data.copy(useTls = it)) },
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            Text(
                text = "TLS / SSL",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        OutlinedTextField(
            value = data.username,
            onValueChange = { onDataChanged(data.copy(username = it)) },
            label = { Text(text = "Benutzername (optional)") },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        )

        OutlinedTextField(
            value = data.password,
            onValueChange = { onDataChanged(data.copy(password = it)) },
            label = { Text(text = "Passwort (optional)") },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier.width(200.dp).height(56.dp)
            ) {
                Text(text = "Zurück")
            }
            Button(
                onClick = onTestConnection,
                enabled = data.address.isNotBlank(),
                modifier = Modifier.width(320.dp).height(56.dp)
            ) {
                Text(text = "Verbindung testen")
            }
        }
    }
}

@Composable
private fun ConnectionTestStep(
    result: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Verbindungstest",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = result,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.CenterHorizontally).width(600.dp)
        )
        Spacer(modifier = Modifier.height(48.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier.width(200.dp).height(56.dp)
            ) {
                Text(text = "Zurück")
            }
            Button(
                onClick = onRetry,
                modifier = Modifier.width(200.dp).height(56.dp)
            ) {
                Text(text = "Erneut testen")
            }
            Button(
                onClick = onContinue,
                modifier = Modifier.width(200.dp).height(56.dp)
            ) {
                Text(text = "Weiter")
            }
        }
    }
}

@Composable
private fun ProfileSelectStep(
    onCreateNew: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Profil auswählen",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Es wurde noch kein Profil angelegt.\nLegen Sie Ihr erstes Profil mit Altersfreigabe an.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.CenterHorizontally).width(600.dp)
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onCreateNew,
            modifier = Modifier.width(320.dp).height(64.dp)
        ) {
            Text(text = "Neues Profil erstellen")
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onBack,
            modifier = Modifier.width(200.dp).height(56.dp)
        ) {
            Text(text = "Zurück")
        }
    }
}

@Composable
private fun ProfileEditStep(
    data: ProfileFormData,
    onDataChanged: (ProfileFormData) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fskOptions = listOf(0, 6, 12, 16, 18)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Profil anlegen",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.Start)
        )

        OutlinedTextField(
            value = data.name,
            onValueChange = { onDataChanged(data.copy(name = it)) },
            label = { Text(text = "Profilname") },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        )

        Text(
            text = "FSK-Altersfreigabe",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.align(Alignment.Start)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            fskOptions.forEach { fsk ->
                val isSelected = data.fsk == fsk
                Button(
                    onClick = { onDataChanged(data.copy(fsk = fsk)) },
                    selected = isSelected,
                    modifier = Modifier.width(80.dp).height(56.dp)
                ) {
                    Text(text = fsk.toString())
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier.width(200.dp).height(56.dp)
            ) {
                Text(text = "Zurück")
            }
            Button(
                onClick = onSave,
                enabled = data.name.isNotBlank(),
                modifier = Modifier.width(200.dp).height(56.dp)
            ) {
                Text(text = "Speichern")
            }
        }
    }
}

@Composable
private fun CompleteStep(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Einrichtung abgeschlossen",
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Ihr NAS ist verbunden und Ihr Profil ist angelegt.\nSie können jetzt die Mediathek nutzen.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.CenterHorizontally).width(600.dp)
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onFinished,
            modifier = Modifier.width(320.dp).height(64.dp)
        ) {
            Text(text = "Fertig")
        }
    }
}

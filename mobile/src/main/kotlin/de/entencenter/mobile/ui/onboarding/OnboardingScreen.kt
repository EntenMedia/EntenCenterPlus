package de.entencenter.mobile.ui.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.requestFocus
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardType
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

data class NasSetupResult(
    val nasType: NasType,
    val host: String,
    val port: Int,
    val shareName: String,
    val username: String,
    val password: String,
    val useSsl: Boolean,
    val fskRating: FskRating,
    val termsAccepted: Boolean
)

enum class NasType {
    SMB, WEBDAV, FTP, SFTP, NFS, DLNA
}

data class FskRating(val value: Int, val label: String)

enum class OnboardingStep {
    WELCOME, NAS_TYPE, CONNECTION, PROFILE, FINISH
}

@Composable
fun OnboardingScreen(
    onFinished: (NasSetupResult) -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var nasType by remember { mutableStateOf<NasType?>(null) }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    var shareName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var useSsl by remember { mutableStateOf(true) }
    var fskRating by remember { mutableStateOf<FskRating?>(null) }
    var termsAccepted by remember { mutableStateOf(false) }

    val fskOptions = listOf(
        FskRating(0, "FSK 0"),
        FskRating(6, "FSK 6"),
        FskRating(12, "FSK 12"),
        FskRating(16, "FSK 16"),
        FskRating(18, "FSK 18")
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
            progress = when (step) {
                OnboardingStep.WELCOME -> 0f
                OnboardingStep.NAS_TYPE -> 0.25f
                OnboardingStep.CONNECTION -> 0.5f
                OnboardingStep.PROFILE -> 0.75f
                OnboardingStep.FINISH -> 1f
            }
        )

        Text(
            text = when (step) {
                OnboardingStep.WELCOME -> "Willkommen beim NAS-Mediacenter"
                OnboardingStep.NAS_TYPE -> "NAS auswählen"
                OnboardingStep.CONNECTION -> "Verbindung einrichten"
                OnboardingStep.PROFILE -> "Jugendschutz & Profil"
                OnboardingStep.FINISH -> "Fertig"
            },
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 24.dp, horizontal = 32.dp)
        )

        Text(
            text = when (step) {
                OnboardingStep.WELCOME -> "Richten Sie Ihren persönlichen Medienzugriff auf Ihr NAS ein. Alle Daten bleiben auf Ihrem NAS im EU-Raum."
                OnboardingStep.NAS_TYPE -> "Wählen Sie das Protokoll Ihres NAS-Servers aus."
                OnboardingStep.CONNECTION -> "Geben Sie die Zugangsdaten für Ihr NAS ein."
                OnboardingStep.PROFILE -> "Legen Sie das FSK-Profil und die Nutzungsbedingungen fest."
                OnboardingStep.FINISH -> "Ihr NAS-Mediacenter ist bereit zur Nutzung."
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 32.dp),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        when (step) {
            OnboardingStep.WELCOME -> WelcomeStep(onNext = { step = OnboardingStep.NAS_TYPE })
            OnboardingStep.NAS_TYPE -> NasTypeStep(
                selectedType = nasType,
                onTypeSelected = { nasType = it },
                onNext = { if (nasType != null) step = OnboardingStep.CONNECTION }
            )
            OnboardingStep.CONNECTION -> ConnectionStep(
                host = host,
                port = port,
                shareName = shareName,
                username = username,
                password = password,
                useSsl = useSsl,
                onHostChanged = { host = it },
                onPortChanged = { port = it },
                onShareNameChanged = { shareName = it },
                onUsernameChanged = { username = it },
                onPasswordChanged = { password = it },
                onUseSslChanged = { useSsl = it },
                onBack = { step = OnboardingStep.NAS_TYPE },
                onNext = { if (host.isNotBlank() && username.isNotBlank()) step = OnboardingStep.PROFILE }
            )
            OnboardingStep.PROFILE -> ProfileStep(
                fskOptions = fskOptions,
                selectedFsk = fskRating,
                onFskSelected = { fskRating = it },
                termsAccepted = termsAccepted,
                onTermsChanged = { termsAccepted = it },
                onBack = { step = OnboardingStep.CONNECTION },
                onNext = { if (fskRating != null && termsAccepted) step = OnboardingStep.FINISH }
            )
            OnboardingStep.FINISH -> FinishStep(
                result = NasSetupResult(
                    nasType = nasType ?: NasType.SMB,
                    host = host,
                    port = port.toIntOrNull() ?: 445,
                    shareName = shareName,
                    username = username,
                    password = password,
                    useSsl = useSsl,
                    fskRating = fskRating ?: fskOptions.first(),
                    termsAccepted = termsAccepted
                ),
                onFinished = onFinished
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onKeyEvent {
                if (it.key == Key.ENTER || it.key == Key.DPAD_CENTER || it.key == Key.NUMPAD_ENTER) {
                    onNext()
                    true
                } else false
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Home,
            contentDescription = "Willkommen",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onNext,
            modifier = Modifier
                .width(200.dp)
                .focusRequester(focusRequester)
                .requestFocus()
        ) {
            Text("Weiter")
        }
    }
}

@Composable
private fun NasTypeStep(
    selectedType: NasType?,
    onTypeSelected: (NasType) -> Unit,
    onNext: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onKeyEvent {
                if ((it.key == Key.ENTER || it.key == Key.DPAD_CENTER || it.key == Key.NUMPAD_ENTER) && selectedType != null) {
                    onNext()
                    true
                } else false
            }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(NasType.values(), key = { it }) { type ->
                val isSelected = selectedType == type
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .width(300.dp)
                        .clickable { onTypeSelected(type) }
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer
                    ),
                    elevation = if (isSelected) 4.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val icon = when (type) {
                            NasType.SMB -> Icons.Default.Wifi
                            NasType.WEBDAV -> Icons.Default.Web
                            NasType.FTP -> Icons.Default.Folder
                            NasType.SFTP -> Icons.Default.FolderShared
                            NasType.NFS -> Icons.Default.HardDrive
                            NasType.DLNA -> Icons.Default.Cast
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = when (type) {
                                NasType.SMB -> "SMB / CIFS"
                                NasType.WEBDAV -> "WebDAV (HTTPS)"
                                NasType.FTP -> "FTP"
                                NasType.SFTP -> "SFTP"
                                NasType.NFS -> "NFS"
                                NasType.DLNA -> "UPnP / DLNA"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = { onNext() },
                enabled = selectedType != null,
                modifier = Modifier.width(200.dp)
            ) {
                Text("Weiter")
            }
        }
    }
}

@Composable
private fun ConnectionStep(
    host: String,
    port: String,
    shareName: String,
    username: String,
    password: String,
    useSsl: Boolean,
    onHostChanged: (String) -> Unit,
    onPortChanged: (String) -> Unit,
    onShareNameChanged: (String) -> Unit,
    onUsernameChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onUseSslChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OutlinedTextField(
            value = host,
            onValueChange = onHostChanged,
            label = { Text("Host / IP-Adresse") },
            placeholder = { Text("z. B. 192.168.1.100 oder nas.example.com") },
            modifier = Modifier.fillMaxWidth().width(400.dp),
            leadingIcon = { Icon(imageVector = Icons.Default.NetworkNode, contentDescription = null) }
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().width(400.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = port,
                onValueChange = onPortChanged,
                label = { Text("Port") },
                modifier = Modifier.weight(1f),
                leadingIcon = { Icon(imageVector = Icons.Default.Lan, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = shareName,
                onValueChange = onShareNameChanged,
                label = { Text("Freigabe / Pfad") },
                modifier = Modifier.weight(2f),
                leadingIcon = { Icon(imageVector = Icons.Default.Folder, contentDescription = null) }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().width(400.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = username,
                onValueChange = onUsernameChanged,
                label = { Text("Benutzername") },
                modifier = Modifier.weight(1f),
                leadingIcon = { Icon(imageVector = Icons.Default.Person, contentDescription = null) }
            )
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChanged,
                label = { Text("Passwort") },
                modifier = Modifier.weight(1f),
                leadingIcon = { Icon(imageVector = Icons.Default.Lock, contentDescription = null) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().width(400.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = useSsl,
                onCheckedChange = onUseSslChanged
            )
            Text("SSL / TLS verwenden", modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier.width(200.dp)
            ) {
                Text("Zurück")
            }
            Button(
                onClick = onNext,
                enabled = host.isNotBlank() && username.isNotBlank(),
                modifier = Modifier.width(200.dp)
            ) {
                Text("Weiter")
            }
        }
    }
}

@Composable
private fun ProfileStep(
    fskOptions: List<FskRating>,
    selectedFsk: FskRating?,
    onFskSelected: (FskRating) -> Unit,
    termsAccepted: Boolean,
    onTermsChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Jugendschutz (FSK)",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth().width(400.dp).padding(bottom = 12.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxWidth().width(400.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(fskOptions, key = { it.value }) { rating ->
                val isSelected = selectedFsk?.value == rating.value
                RadioButton(
                    selected = isSelected,
                    onClick = { onFskSelected(rating) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rating.label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "Freigegeben ab ${rating.value} Jahren",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth().width(400.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = termsAccepted,
                onCheckedChange = onTermsChanged
            )
            Text(
                text = "Ich akzeptiere die Nutzungsbedingungen und bestätige, dass ich das ausgewählte FSK-Profil einhalte.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier.width(200.dp)
            ) {
                Text("Zurück")
            }
            Button(
                onClick = onNext,
                enabled = selectedFsk != null && termsAccepted,
                modifier = Modifier.width(200.dp)
            ) {
                Text("Fertigstellen")
            }
        }
    }
}

@Composable
private fun FinishStep(
    result: NasSetupResult,
    onFinished: (NasSetupResult) -> Unit
) {
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Fertiggestellt",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Einrichtung abgeschlossen",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "NAS: ${result.nasType.name} (${result.host}:${result.port})\nFreigabe: ${result.shareName}\nBenutzer: ${result.username}\nFSK: ${result.fskRating.label}",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        Button(
            onClick = { onFinished(result) },
            modifier = Modifier
                .width(200.dp)
                .focusRequester(focusRequester)
                .requestFocus()
        ) {
            Text("Öffnen")
        }
    }
}

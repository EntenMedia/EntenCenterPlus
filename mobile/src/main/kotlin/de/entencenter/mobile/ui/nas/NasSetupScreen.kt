package de.entencenter.mobile.ui.nas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import de.entencenter.core.network.nas.NasConfig
import de.entencenter.core.network.nas.NasProtocol

data class NasSetupUiState(
    val protocols: List<NasProtocol> = emptyList(),
    val selectedProtocol: NasProtocol? = null,
    val displayName: String = "",
    val host: String = "",
    val port: String = "",
    val sharePath: String = "",
    val domain: String = "",
    val username: String = "",
    val password: String = "",
    val authMethod: AuthMethod = AuthMethod.USER_PASSWORD,
    val useSsl: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val connectionMessage: String? = null,
    val isConnected: Boolean = false,
    val result: NasSetupResult? = null
)

sealed class NasSetupResult {
    data class Success(val config: NasConfig) : NasSetupResult()
    data class Failure(val message: String) : NasSetupResult()
}

sealed class NasSetupEvent {
    data class ProtocolSelected(val protocol: NasProtocol) : NasSetupEvent()
    data class DisplayNameChanged(val value: String) : NasSetupEvent()
    data class HostChanged(val value: String) : NasSetupEvent()
    data class PortChanged(val value: String) : NasSetupEvent()
    data class SharePathChanged(val value: String) : NasSetupEvent()
    data class DomainChanged(val value: String) : NasSetupEvent()
    data class UsernameChanged(val value: String) : NasSetupEvent()
    data class PasswordChanged(val value: String) : NasSetupEvent()
    data class AuthMethodChanged(val method: AuthMethod) : NasSetupEvent()
    data class UseSslChanged(val value: Boolean) : NasSetupEvent()
    object TestConnection : NasSetupEvent()
    object SaveNas : NasSetupEvent()
    object Back : NasSetupEvent()
}

enum class AuthMethod {
    GUEST, USER_PASSWORD, API_TOKEN, SSH_KEY
}

private object PasswordVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            AnnotatedString("•" * text.text.length),
            OffsetMapping { originalIndex -> originalIndex }
        )
    }
}

@Composable
fun NasSetupScreen(
    onNasAdded: (NasConfig) -> Unit,
    onBack: () -> Unit,
    viewModel: NasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var passwordVisible by remember { mutableStateOf(false) }
    var protocolExpanded by remember { mutableStateOf(false) }
    var authExpanded by remember { mutableStateOf(false) }

    var resultHandled by remember { mutableStateOf<Any?>(null) }
    if (uiState.result != null && resultHandled != uiState.result) {
        resultHandled = uiState.result
        if (uiState.result is NasSetupResult.Success) {
            onNasAdded(uiState.result.config)
        }
    }

    val showCredentials = uiState.authMethod != AuthMethod.GUEST
    val showSsl = uiState.selectedProtocol != null &&
        listOf("WEBDAV", "HTTPS", "FTPS", "SFTP").contains(uiState.selectedProtocol!!.name)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Neues NAS hinzufügen",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Verbinden Sie EntenCenter+ mit Ihrem Netzwerkspeicher.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        ExposedDropdownMenuBox(
            expanded = protocolExpanded,
            onExpandedChange = { protocolExpanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = uiState.selectedProtocol?.name?.replace("_", " ") ?: "Protokoll wählen",
                onValueChange = {},
                label = { Text("Protokoll") },
                leadingIcon = { Icon(imageVector = Icons.Default.Wifi, contentDescription = null) },
                readOnly = true,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownMenu(
                expanded = protocolExpanded,
                onDismissRequest = { protocolExpanded = false }
            ) {
                uiState.protocols.forEach { protocol ->
                    DropdownMenuItem(
                        onClick = {
                            protocolExpanded = false
                            viewModel.onEvent(NasSetupEvent.ProtocolSelected(protocol))
                        },
                        text = { Text(protocol.name.replace("_", " ")) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = uiState.displayName,
            onValueChange = { viewModel.onEvent(NasSetupEvent.DisplayNameChanged(it)) },
            label = { Text("Anzeigename") },
            placeholder = { Text("z. B. Heim-NAS") },
            leadingIcon = { Icon(imageVector = Icons.Default.Storage, contentDescription = null) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = uiState.host,
            onValueChange = { viewModel.onEvent(NasSetupEvent.HostChanged(it)) },
            label = { Text("Host / IP-Adresse") },
            placeholder = { Text("192.168.1.100 oder nas.example.com") },
            leadingIcon = { Icon(imageVector = Icons.Default.Public, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.port,
                onValueChange = { viewModel.onEvent(NasSetupEvent.PortChanged(it)) },
                label = { Text("Port") },
                placeholder = { Text("445") },
                leadingIcon = { Icon(imageVector = Icons.Default.Keyboard, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = uiState.sharePath,
                onValueChange = { viewModel.onEvent(NasSetupEvent.SharePathChanged(it)) },
                label = { Text("Pfad / Share") },
                placeholder = { Text("/volume1/media") },
                leadingIcon = { Icon(imageVector = Icons.Default.Folder, contentDescription = null) },
                modifier = Modifier.weight(2f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = uiState.domain,
            onValueChange = { viewModel.onEvent(NasSetupEvent.DomainChanged(it)) },
            label = { Text("Domain / Arbeitsgruppe") },
            placeholder = { Text("WORKGROUP") },
            leadingIcon = { Icon(imageVector = Icons.Default.Web, contentDescription = null) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        ExposedDropdownMenuBox(
            expanded = authExpanded,
            onExpandedChange = { authExpanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = uiState.authMethod.name,
                onValueChange = {},
                label = { Text("Authentifizierung") },
                leadingIcon = { Icon(imageVector = Icons.Default.Login, contentDescription = null) },
                readOnly = true,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownMenu(
                expanded = authExpanded,
                onDismissRequest = { authExpanded = false }
            ) {
                AuthMethod.values().forEach { method ->
                    DropdownMenuItem(
                        onClick = {
                            authExpanded = false
                            viewModel.onEvent(NasSetupEvent.AuthMethodChanged(method))
                        },
                        text = { Text(method.name) }
                    )
                }
            }
        }

        if (showCredentials) {
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = uiState.username,
                onValueChange = { viewModel.onEvent(NasSetupEvent.UsernameChanged(it)) },
                label = { Text("Benutzername") },
                placeholder = { Text("admin") },
                leadingIcon = { Icon(imageVector = Icons.Default.Person, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = uiState.password,
                onValueChange = { viewModel.onEvent(NasSetupEvent.PasswordChanged(it)) },
                label = { Text("Passwort") },
                placeholder = { Text("••••••••") },
                leadingIcon = { Icon(imageVector = Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showSsl) {
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = uiState.useSsl,
                    onCheckedChange = { viewModel.onEvent(NasSetupEvent.UseSslChanged(it)) }
                )
                Text(
                    text = "SSL / TLS verwenden",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        uiState.error?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }

        uiState.connectionMessage?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (uiState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.onEvent(NasSetupEvent.TestConnection) },
                    enabled = uiState.host.isNotEmpty() && uiState.selectedProtocol != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Verbindung testen")
                }

                Button(
                    onClick = { viewModel.onEvent(NasSetupEvent.SaveNas) },
                    enabled = uiState.host.isNotEmpty() && uiState.displayName.isNotEmpty() && uiState.selectedProtocol != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Speichern")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = onBack) {
            Text("Abbrechen")
        }
    }
}

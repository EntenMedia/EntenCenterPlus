package de.entencenter.mobile.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardType
import androidx.compose.foundation.text.PasswordVisualTransformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.runtime.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.entencenter.core.data.model.FskRating
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ProfileEditViewModel : ViewModel() {

    data class UiState(
        val displayName: String = "",
        val email: String = "",
        val fskRating: FskRating = FskRating.FSK_0,
        val pinEnabled: Boolean = false,
        val pin: String = "",
        val pinError: String? = null,
        val nasName: String = "",
        val nasHost: String = "",
        val nasPort: Int = 445,
        val nasProtocol: String = "SMB 3",
        val nasPassword: String = "",
        val isSaveEnabled: Boolean = false
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var originalDisplayName: String = ""
    private var originalEmail: String = ""
    private var originalFskRating: FskRating = FskRating.FSK_0
    private var originalPinEnabled: Boolean = false
    private var originalPin: String = ""
    private var originalNasName: String = ""
    private var originalNasHost: String = ""
    private var originalNasPort: Int = 445
    private var originalNasProtocol: String = "SMB 3"
    private var originalNasPassword: String = ""

    private fun updateState(block: (UiState) -> UiState) {
        _uiState.update { current -> block(current) }
        recalculateSaveEnabled()
    }

    private fun recalculateSaveEnabled() {
        val current = _uiState.value
        val hasChanges = current.displayName != originalDisplayName ||
            current.email != originalEmail ||
            current.fskRating != originalFskRating ||
            current.pinEnabled != originalPinEnabled ||
            current.pin != originalPin ||
            current.nasName != originalNasName ||
            current.nasHost != originalNasHost ||
            current.nasPort != originalNasPort ||
            current.nasProtocol != originalNasProtocol ||
            current.nasPassword != originalNasPassword

        var isValid = current.displayName.isNotBlank() && current.email.isNotBlank()
        if (current.pinEnabled) {
            isValid = isValid && current.pin.length >= 4 && current.pinError == null
        }
        if (current.nasName.isNotBlank()) {
            isValid = isValid && current.nasHost.isNotBlank() && current.nasPort in 1..65535
        }

        _uiState.update { it.copy(isSaveEnabled = hasChanges && isValid) }
    }

    fun onDisplayNameChange(value: String) {
        updateState { it.copy(displayName = value) }
    }

    fun onEmailChange(value: String) {
        updateState { it.copy(email = value) }
    }

    fun onFskRatingChange(value: FskRating) {
        updateState { it.copy(fskRating = value) }
    }

    fun onPinEnabledChange(enabled: Boolean) {
        updateState { it.copy(pinEnabled = enabled, pin = if (enabled) it.pin else "", pinError = null) }
    }

    fun onPinChange(value: String) {
        var error: String? = null
        if (value.isNotEmpty() && value.length < 4) {
            error = "PIN muss mindestens 4 Zeichen enthalten"
        }
        updateState { it.copy(pin = value, pinError = error) }
    }

    fun onNasNameChange(value: String) {
        updateState { it.copy(nasName = value) }
    }

    fun onNasHostChange(value: String) {
        updateState { it.copy(nasHost = value) }
    }

    fun onNasPortChange(value: String) {
        val port = value.toIntOrNull() ?: 445
        updateState { it.copy(nasPort = port.coerceIn(1, 65535)) }
    }

    fun onNasProtocolChange(value: String) {
        updateState { it.copy(nasProtocol = value) }
    }

    fun onNasPasswordChange(value: String) {
        updateState { it.copy(nasPassword = value) }
    }

    fun onSave() {
        val current = _uiState.value
        originalDisplayName = current.displayName
        originalEmail = current.email
        originalFskRating = current.fskRating
        originalPinEnabled = current.pinEnabled
        originalPin = current.pin
        originalNasName = current.nasName
        originalNasHost = current.nasHost
        originalNasPort = current.nasPort
        originalNasProtocol = current.nasProtocol
        originalNasPassword = current.nasPassword
        _uiState.update { it.copy(pinError = null, isSaveEnabled = false) }
    }

    fun onReset() {
        _uiState.update { it.copy(
            displayName = originalDisplayName,
            email = originalEmail,
            fskRating = originalFskRating,
            pinEnabled = originalPinEnabled,
            pin = originalPin,
            pinError = null,
            nasName = originalNasName,
            nasHost = originalNasHost,
            nasPort = originalNasPort,
            nasProtocol = originalNasProtocol,
            nasPassword = originalNasPassword,
            isSaveEnabled = false
        ) }
    }
}

@Composable
fun ProfileEditScreen(
    viewModel: ProfileEditViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showFskMenu by remember { mutableStateOf(false) }
    var showProtocolMenu by remember { mutableStateOf(false) }

    val fskOptions = listOf(
        FskRating.FSK_0 to "Freigabe ohne Altersbeschränkung (FSK 0)",
        FskRating.FSK_6 to "Freigabe ab 6 Jahren (FSK 6)",
        FskRating.FSK_12 to "Freigabe ab 12 Jahren (FSK 12)",
        FskRating.FSK_16 to "Freigabe ab 16 Jahren (FSK 16)",
        FskRating.FSK_18 to "Freigabe ab 18 Jahren (FSK 18)"
    )

    val protocolOptions = listOf("SMB 2", "SMB 3", "WebDAV (HTTPS)", "FTP", "FTPS", "SFTP", "NFS")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Profil bearbeiten") },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Persönliche Einstellungen",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, top = 8.dp, bottom = 16.dp)
            )

            OutlinedTextField(
                value = uiState.displayName,
                onValueChange = { viewModel.onDisplayNameChange(it) },
                label = { Text(text = "Anzeigename") },
                placeholder = { Text(text = "Max Mustermann") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            OutlinedTextField(
                value = uiState.email,
                onValueChange = { viewModel.onEmailChange(it) },
                label = { Text(text = "E-Mail-Adresse") },
                placeholder = { Text(text = "max@example.de") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, top = 16.dp)
            )

            DropdownMenu(
                expanded = showFskMenu,
                onDismissRequest = { showFskMenu = false },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, top = 16.dp)
            ) {
                fskOptions.forEach { (rating, label) ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            viewModel.onFskRatingChange(rating)
                            showFskMenu = false
                        }
                    )
                }
            }

            OutlinedTextField(
                value = fskOptions.first { it.first == uiState.fskRating }.second,
                onValueChange = {},
                readOnly = true,
                label = { Text(text = "Jugendschutz (FSK)") },
                leadingIcon = {
                    IconButton(onClick = { showFskMenu = true }) {
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, top = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PIN-Schutz aktivieren",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = uiState.pinEnabled,
                    onCheckedChange = { viewModel.onPinEnabledChange(it) },
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            if (uiState.pinEnabled) {
                OutlinedTextField(
                    value = uiState.pin,
                    onValueChange = { viewModel.onPinChange(it) },
                    label = { Text(text = "PIN (mindestens 4 Ziffern)") },
                    placeholder = { Text(text = "••••") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, top = 16.dp)
                )
                uiState.pinError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp, top = 4.dp)
                    )
                }
            }

            Text(
                text = "NAS-Verbindung",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, top = 32.dp, bottom = 8.dp)
            )

            OutlinedTextField(
                value = uiState.nasName,
                onValueChange = { viewModel.onNasNameChange(it) },
                label = { Text(text = "NAS-Name") },
                placeholder = { Text(text = "Mein NAS") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            OutlinedTextField(
                value = uiState.nasHost,
                onValueChange = { viewModel.onNasHostChange(it) },
                label = { Text(text = "Host / IP-Adresse") },
                placeholder = { Text(text = "192.168.1.100 oder nas.example.de") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, top = 16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, top = 16.dp)
            ) {
                OutlinedTextField(
                    value = uiState.nasPort.toString(),
                    onValueChange = { viewModel.onNasPortChange(it) },
                    label = { Text(text = "Port") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(16.dp))

                DropdownMenu(
                    expanded = showProtocolMenu,
                    onDismissRequest = { showProtocolMenu = false },
                    modifier = Modifier.weight(1f)
                ) {
                    protocolOptions.forEach { protocol ->
                        DropdownMenuItem(
                            text = { Text(text = protocol) },
                            onClick = {
                                viewModel.onNasProtocolChange(protocol)
                                showProtocolMenu = false
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.nasProtocol,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(text = "Protokoll") },
                    leadingIcon = {
                        IconButton(onClick = { showProtocolMenu = true }) {
                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = uiState.nasPassword,
                onValueChange = { viewModel.onNasPasswordChange(it) },
                label = { Text(text = "NAS-Passwort") },
                placeholder = { Text(text = "••••••••") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, top = 16.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { viewModel.onReset() }
                ) {
                    Text(text = "Abbrechen")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = uiState.isSaveEnabled,
                    onClick = { viewModel.onSave() }
                ) {
                    Text(text = "Speichern")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

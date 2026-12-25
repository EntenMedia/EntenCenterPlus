package de.entencenter.tv.ui.nas

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus
import androidx.compose.foundation.focus.FocusRequester
import androidx.compose.foundation.focus.focusProperties
import androidx.compose.foundation.focus.focusRequester
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.PasswordVisualTransformation
import androidx.compose.foundation.text.VisualTransformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import de.entencenter.core.data.local.dao.NasCredentialDao
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.model.NasCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class NasProtocol(val label: String, val defaultPort: Int) {
    SMB("SMB 2/3", 445),
    WEBDAV("WebDAV (HTTPS)", 443),
    FTP("FTP", 21),
    FTPS("FTP/FTPS", 990),
    SFTP("SFTP", 22),
    NFS("NFS", 2049)
}

data class NasSetupUiState(
    val name: String = "",
    val host: String = "",
    val port: String = "",
    val username: String = "",
    val password: String = "",
    val domain: String = "",
    val sharePath: String = "",
    val protocol: NasProtocol = NasProtocol.SMB,
    val fskRating: FskRating = FskRating.FSK_0,
    val showPassword: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val success: Boolean = false
)

class NasSetupViewModel(private val dao: NasCredentialDao) : ViewModel() {

    private val _uiState = MutableStateFlow(NasSetupUiState())
    val uiState: StateFlow<NasSetupUiState> = _uiState.asStateFlow()

    private val encryption = CredentialEncryption()

    fun updateName(value: String) = _uiState.update { it.copy(name = value) }
    fun updateHost(value: String) = _uiState.update { it.copy(host = value) }
    fun updatePort(value: String) = _uiState.update { it.copy(port = value) }
    fun updateUsername(value: String) = _uiState.update { it.copy(username = value) }
    fun updatePassword(value: String) = _uiState.update { it.copy(password = value) }
    fun updateDomain(value: String) = _uiState.update { it.copy(domain = value) }
    fun updateSharePath(value: String) = _uiState.update { it.copy(sharePath = value) }
    fun toggleShowPassword() = _uiState.update { it.copy(showPassword = !it.showPassword) }
    fun clearError() = _uiState.update { it.copy(error = null) }

    fun selectProtocol(protocol: NasProtocol) =
        _uiState.update { it.copy(protocol = protocol, port = protocol.defaultPort.toString()) }

    fun selectFskRating(rating: FskRating) = _uiState.update { it.copy(fskRating = rating) }

    fun save() = viewModelScope.launch {
        val state = _uiState.value
        if (state.name.isBlank() || state.host.isBlank()) {
            _uiState.update { it.copy(error = "Name und Host sind erforderlich.") }
            return@launch
        }
        _uiState.update { it.copy(isSaving = true, error = null) }
        try {
            val encryptedPassword = if (state.password.isNotBlank()) {
                encryption.encrypt(state.password)
            } else ""
            val credential = NasCredential(
                name = state.name,
                host = state.host,
                port = state.port.toIntOrNull() ?: state.protocol.defaultPort,
                username = state.username,
                password = encryptedPassword,
                protocol = state.protocol.label,
                domain = state.domain.takeIf { it.isNotBlank() },
                sharePath = state.sharePath.takeIf { it.isNotBlank() },
                fskRating = state.fskRating
            )
            withContext(Dispatchers.IO) {
                dao.insert(credential)
            }
            _uiState.update { it.copy(isSaving = false, success = true) }
        } catch (e: Exception) {
            _uiState.update { it.copy(isSaving = false, error = "Speichern fehlgeschlagen: ${e.message}" ) }
        }
    }
}

object CredentialEncryption {

    private const val KEY_ALIAS = "de_entencenter_nas_credential_v1"
    private const val TRANSFORMATION = "${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_GCM}/${KeyProperties.ENCRYPTION_PADDING_NONE}"
    private const val IV_SIZE = 12

    private fun keyStore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun generateKey() {
        val ks = keyStore()
        if (ks.containsAlias(KEY_ALIAS)) return
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        kg.generateKey()
    }

    private fun secretKey(): SecretKey {
        generateKey()
        return keyStore().getKey(KEY_ALIAS, null) as SecretKey
    }

    fun encrypt(plaintext: String): String {
        val key = secretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = ByteArray(IV_SIZE)
        java.security.SecureRandom().nextBytes(iv)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray())
        return Base64.getEncoder().encodeToString(iv + ciphertext)
    }

    fun decrypt(ciphertextBase64: String): String {
        val data = Base64.getDecoder().decode(ciphertextBase64)
        val iv = data.copyOfRange(0, IV_SIZE)
        val ciphertext = data.copyOfRange(IV_SIZE, data.size)
        val key = secretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext))
    }
}

@Composable
fun NasSetupScreen(
    viewModel: NasSetupViewModel,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    NasSetupForm(
        state = state,
        viewModel = viewModel,
        scope = scope,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
private fun NasSetupForm(
    state: NasSetupUiState,
    viewModel: NasSetupViewModel,
    scope: CoroutineScope,
    onBack: () -> Unit,
    modifier: Modifier
) {
    val nameFocusRequester = remember { FocusRequester() }
    val hostFocusRequester = remember { FocusRequester() }
    val portFocusRequester = remember { FocusRequester() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "NAS hinzufügen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .focusProperties {
                    left = null
                    right = null
                }
        ) {
            item {
                Text(
                    text = "Neues NAS-Profil",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 24.dp)
                )
            }

            state.error?.let { error ->
                item {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )
                }
            }

            if (state.success) {
                item {
                    Text(
                        text = "NAS erfolgreich gespeichert.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { viewModel.updateName(it) },
                    label = { Text("Name") },
                    placeholder = { Text("z. B. Wohnzimmer-NAS") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardOptions.Capitalization.None),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .focusRequester(nameFocusRequester),
                    singleLine = true,
                    imeAction = ImeAction.Next,
                    onImeActionPerformed = { hostFocusRequester.requestFocus() }
                )
            }

            item {
                OutlinedTextField(
                    value = state.host,
                    onValueChange = { viewModel.updateHost(it) },
                    label = { Text("Host / IP-Adresse") },
                    placeholder = { Text("192.168.1.100 oder nas.example.com") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardOptions.Capitalization.None),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .focusRequester(hostFocusRequester),
                    singleLine = true,
                    imeAction = ImeAction.Next,
                    onImeActionPerformed = { portFocusRequester.requestFocus() }
                )
            }

            item {
                OutlinedTextField(
                    value = state.port,
                    onValueChange = { viewModel.updatePort(it) },
                    label = { Text("Port") },
                    keyboardOptions = KeyboardOptions(inputType = KeyboardOptions.InputType.Number),
                    modifier = Modifier
                        .width(120.dp)
                        .padding(bottom = 16.dp)
                        .focusRequester(portFocusRequester),
                    singleLine = true,
                    imeAction = ImeAction.Next
                )
            }

            item {
                Text(
                    text = "Protokoll",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                SegmentedButton(
                    selectedValue = state.protocol,
                    onValueChange = { viewModel.selectProtocol(it) },
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    items(NasProtocol.values().toList()) { protocol ->
                        SegmentedButtonItem(
                            value = protocol,
                            label = { Text(protocol.label) }
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = state.username,
                    onValueChange = { viewModel.updateUsername(it) },
                    label = { Text("Benutzername") },
                    placeholder = { Text("admin") },
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 16.dp),
                    singleLine = true,
                    imeAction = ImeAction.Next
                )
            }

            item {
                OutlinedTextField(
                    value = state.password,
                    onValueChange = { viewModel.updatePassword(it) },
                    label = { Text("Passwort") },
                    placeholder = { Text("••••••••") },
                    visualTransformation = if (state.showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(inputType = KeyboardOptions.InputType.Password),
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 8.dp),
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = { viewModel.toggleShowPassword() }
                        ) {
                            Icon(
                                imageVector = if (state.showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (state.showPassword) "Passwort ausblenden" else "Passwort anzeigen"
                            )
                        }
                    }
                )
            }

            item {
                OutlinedTextField(
                    value = state.domain,
                    onValueChange = { viewModel.updateDomain(it) },
                    label = { Text("Domain (optional)") },
                    placeholder = { Text("WORKGROUP") },
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 16.dp),
                    singleLine = true,
                    imeAction = ImeAction.Next
                )
            }

            item {
                OutlinedTextField(
                    value = state.sharePath,
                    onValueChange = { viewModel.updateSharePath(it) },
                    label = { Text("Freigabepfad (optional)") },
                    placeholder = { Text("/media/filme") },
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 24.dp),
                    singleLine = true,
                    imeAction = ImeAction.Done
                )
            }

            item {
                Text(
                    text = "Jugendschutz (FSK)",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                SegmentedButton(
                    selectedValue = state.fskRating,
                    onValueChange = { viewModel.selectFskRating(it) },
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    items(
                        listOf(
                            FskRating.FSK_0,
                            FskRating.FSK_6,
                            FskRating.FSK_12,
                            FskRating.FSK_16,
                            FskRating.FSK_18
                        )
                    ) { rating ->
                        SegmentedButtonItem(
                            value = rating,
                            label = { Text(rating.name.replace("FSK_", "FSK ")) }
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { viewModel.save() },
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text(text = "NAS speichern")
                    }
                }
            }
        }
    }
}

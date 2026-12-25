package de.entencenter.mobile.ui.livetv

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.ImeAction
import androidx.compose.foundation.text.input.PasswordVisualTransformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodelScope
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import java.util.Locale

data class ProviderLoginUiState(
    val providerId: String = "joyn",
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ProviderLoginViewModel @Inject constructor(
    @ApplicationContext private val applicationContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProviderLoginUiState())
    val uiState: StateFlow<ProviderLoginUiState> = _uiState.asStateFlow()

    private val _loginSuccess = MutableStateFlow(false)
    val loginSuccess: StateFlow<Boolean> = _loginSuccess.asStateFlow()

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SCHEME)
        EncryptedSharedPreferences.create(
            "entencenter_provider_login",
            masterKey,
            applicationContext,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var providerId by mutableStateOf("joyn")
        private set

    var username by mutableStateOf("")
        private set

    var password by mutableStateOf("")
        private set

    fun selectProvider(id: String) {
        providerId = id
        _uiState.update { it.copy(providerId = id, error = null) }
    }

    fun updateUsername(value: String) {
        username = value
        _uiState.update { it.copy(username = value, error = null) }
    }

    fun updatePassword(value: String) {
        password = value
        _uiState.update { it.copy(password = value, error = null) }
    }

    fun login() {
        if (username.isBlank()) {
            _uiState.update { it.copy(error = "Bitte gib deinen Benutzernamen ein.") }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(error = "Bitte gib dein Passwort ein.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    delay(600)
                    val editor = prefs.edit()
                    editor.putString("${providerId}_username", username)
                    editor.putString("${providerId}_password", password)
                    editor.apply()
                }
                _uiState.update { it.copy(isLoading = false) }
                _loginSuccess.update { true }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Anmeldung fehlgeschlagen. Bitte versuche es später erneut."
                    )
                }
            }
        }
    }

    fun acknowledgeLoginSuccess() {
        _loginSuccess.update { false }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

@Composable
fun ProviderLoginScreen(
    viewModel: ProviderLoginViewModel,
    onLoginSuccess: (providerId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val loginSuccess by viewModel.loginSuccess.collectAsState()

    LaunchedEffect(loginSuccess) {
        if (loginSuccess) {
            onLoginSuccess(uiState.providerId)
            viewModel.acknowledgeLoginSuccess()
        }
    }

    val isTablet = context.resources.configuration.screenWidthDp >= 600

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val cardWidth = if (isTablet) 520.dp else (LocalConfiguration.current.screenWidthDp.dp - 32.dp)

        Card(
            modifier = Modifier.width(cardWidth).padding(24.dp),
            elevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Anmeldung bei ${providerDisplayName(uiState.providerId)}",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.align(Alignment.Start)
                )

                Text(
                    text = "Speichere deine Zugangsdaten sicher, damit Live-TV-Sender von ${providerDisplayName(uiState.providerId)} geladen werden können.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Start)
                )

                SegmentedButton(
                    selected = uiState.providerId,
                    onValueSelected = { viewModel.selectProvider(it) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButtonValue(
                        value = "joyn",
                        onClick = {}
                    ) {
                        Text(text = "Joyn")
                    }
                    SegmentedButtonValue(
                        value = "zattoo",
                        onClick = {}
                    ) {
                        Text(text = "Zattoo")
                    }
                }

                OutlinedTextField(
                    value = uiState.username,
                    onValueChange = { viewModel.updateUsername(it) },
                    label = { Text(text = "Benutzername / E-Mail") },
                    placeholder = { Text(text = "max.mustermann@example.de") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null
                        )
                    }
                )

                OutlinedTextField(
                    value = uiState.password,
                    onValueChange = { viewModel.updatePassword(it) },
                    label = { Text(text = "Passwort") },
                    placeholder = { Text(text = "••••••••") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null
                        )
                    }
                )

                uiState.error?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Start)
                    )
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isLoading,
                    onClick = {
                        viewModel.clearError()
                        viewModel.login()
                    }
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = "Anmelden")
                    }
                }

                Text(
                    text = "Die Anmeldedaten werden verschlüsselt lokal gespeichert und nur für den Abruf der Senderliste und EPG-Daten verwendet.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Start)
                )
            }
        }
    }
}

private fun providerDisplayName(providerId: String): String = when (providerId) {
    "joyn" -> "Joyn"
    "zattoo" -> "Zattoo"
    else -> providerId.capitalize(Locale.getDefault())
}

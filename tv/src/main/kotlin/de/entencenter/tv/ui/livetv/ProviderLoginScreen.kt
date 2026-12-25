package de.entencenter.tv.ui.livetv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.requestFocus
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.spacedBy
import androidx.compose.foundation.lazy.GridCells
import androidx.compose.foundation.lazy.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Icons
import androidx.compose.material3.KeyboardOptions
import androidx.compose.material3.KeyboardType
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PasswordVisualTransformation
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Title
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.KeyboardType as ComposeKeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.repository.LiveTvRepository

data class ProviderLoginUiState(
    val providers: List<ChannelProvider> = emptyList(),
    val loadingProviderId: String? = null,
    val error: String? = null,
    val loggedInProviderId: String? = null
)

class ProviderLoginViewModel(private val repository: LiveTvRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ProviderLoginUiState())
    val uiState: StateFlow<ProviderLoginUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val providers = repository.getProviders()
                _uiState.value = _uiState.value.copy(providers = providers)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Provider konnten nicht geladen werden: ${e.message ?: "Unbekannter Fehler"}"
                )
            }
        }
    }

    fun login(provider: ChannelProvider, username: String, password: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                loadingProviderId = provider.id,
                error = null
            )
            try {
                val success = repository.login(provider, username, password)
                _uiState.value = _uiState.value.copy(
                    loadingProviderId = null,
                    loggedInProviderId = if (success) provider.id else null,
                    error = if (success) null else "Login fehlgeschlagen. Bitte prüfen Sie Ihre Eingaben."
                )
                if (success) {
                    _uiState.value = _uiState.value.copy(error = null)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loadingProviderId = null,
                    error = e.message ?: "Ein unbekannter Fehler ist aufgetreten."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderLoginScreen(
    viewModel: ProviderLoginViewModel,
    onLoginSuccess: (ChannelProvider) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "TV-Anbieter anmelden",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        uiState.error?.let { error ->
            AlertDialog(
                onDismissRequest = { viewModel.clearError() },
                title = { Text(text = "Fehler") },
                text = { Text(text = error) },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearError() }) {
                        Text(text = "OK")
                    }
                }
            )
        }

        if (uiState.providers.isEmpty()) {
            Text(text = "Keine TV-Anbieter verfügbar.")
        } else {
            LazyVerticalGrid(
                columns = if (LocalConfiguration.current.screenWidthDp >= 600) GridCells.Fixed(2) else GridCells.Fixed(1),
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
            ) {
                items(uiState.providers, key = { it.id }) { provider ->
                    ProviderLoginCard(
                        provider = provider,
                        isLoading = uiState.loadingProviderId == provider.id,
                        isLoggedIn = uiState.loggedInProviderId == provider.id,
                        onLogin = { username, password ->
                            viewModel.login(provider, username, password)
                        },
                        onSuccess = { onLoginSuccess(provider) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderLoginCard(
    provider: ChannelProvider,
    isLoading: Boolean,
    isLoggedIn: Boolean,
    onLogin: (String, String) -> Unit,
    onSuccess: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable {
                if (!isLoggedIn && !isLoading) {
                    focusRequester.requestFocus()
                }
            },
        elevation = if (isLoggedIn) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = provider.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isLoggedIn) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(text = "Benutzername") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    enabled = !isLoading
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(text = "Passwort") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = ComposeKeyboardType.Password),
                    enabled = !isLoading
                )

                Button(
                    onClick = { onLogin(username, password) },
                    enabled = !isLoading && username.isNotEmpty() && password.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text(text = "Anmelden")
                    }
                }
            } else {
                Text(
                    text = "Angemeldet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { onSuccess() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Weiter")
                }
            }
        }
    }
}

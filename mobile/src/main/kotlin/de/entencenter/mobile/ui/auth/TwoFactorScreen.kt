package de.entencenter.mobile.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.keyboard.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.collectAsStateWithLifecycle
import de.entencenter.mobile.ui.auth.AuthViewModel

@Composable
fun TwoFactorScreen(
    onSuccess: () -> Unit = {},
    onCancel: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var code by remember { mutableStateOf("") }

    LaunchedEffect(uiState.isAuthenticated) {
        if (uiState.isAuthenticated) {
            onSuccess()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Zwei-Faktor-Authentifizierung") },
                navigationIcon = {
                    IconButton(onClick = { onCancel() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Authentifizierungs-App",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Geben Sie den sechsstelligen Code ein, der für Ihre Hersteller-Schnittstelle (DSM, QTS, TrueNAS) angezeigt wird.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter { it.isDigit() }.take(6) },
                label = { Text(text = "TOTP-Code") },
                placeholder = { Text(text = "123456") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                maxLength = 6,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null)
                }
            )

            uiState.error?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { onCancel() },
                    enabled = !uiState.isLoading
                ) {
                    Text(text = "Abbrechen")
                }

                Button(
                    onClick = {
                        viewModel.verifyTwoFactor(uiState.session?.id ?: "", code)
                    },
                    enabled = !uiState.isLoading && code.length == 6
                ) {
                    Text(
                        text = if (uiState.isLoading) "Prüfe..." else "Bestätigen"
                    )
                }
            }
        }
    }
}

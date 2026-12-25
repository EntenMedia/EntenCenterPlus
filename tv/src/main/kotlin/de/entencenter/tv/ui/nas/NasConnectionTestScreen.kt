package de.entencenter.tv.ui.nas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.focus.FocusRequester
import androidx.compose.foundation.focus.focusRequester
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material.Button
import androidx.tv.material.Surface
import androidx.tv.material.Text

data class NasConnectionTestUiState(
    val nasName: String = "",
    val protocol: String = "",
    val address: String = "",
    val port: Int = 445,
    val username: String = "",
    val isTesting: Boolean = false,
    val reachabilityOk: Boolean? = null,
    val loginOk: Boolean? = null,
    val permissionsOk: Boolean? = null,
    val errorMessage: String? = null
)

@Composable
fun NasConnectionTestScreen(
    onBack: () -> Unit,
    onTestFinished: (Boolean) -> Unit = {},
    viewModel: NasViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = "Verbindungstest",
            style = MaterialTheme.typography.displayMedium
        )
        Spacer(modifier = Modifier.height(24.dp))

        NasInfoCard(state)

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = { viewModel.testConnection() },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
        ) {
            Text(
                text = if (state.isTesting) "Test läuft…" else "Verbindung testen",
                style = MaterialTheme.typography.titleLarge
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (state.isTesting) {
            LoadingState(message = "NAS-Verbindung wird geprüft…")
        } else {
            if (state.reachabilityOk != null ||
                state.loginOk != null ||
                state.permissionsOk != null ||
                state.errorMessage != null
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TestResultRow(label = "Erreichbarkeit", ok = state.reachabilityOk)
                    TestResultRow(label = "Anmeldung", ok = state.loginOk)
                    TestResultRow(label = "Rechteprüfung", ok = state.permissionsOk)
                }

                Spacer(modifier = Modifier.height(16.dp))

                state.errorMessage?.let { error ->
                    ErrorState(
                        message = error,
                        onRetry = { viewModel.testConnection() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(onClick = onBack) {
                        Text(text = "Zurück")
                    }

                    val allOk = state.reachabilityOk == true &&
                        state.loginOk == true &&
                        state.permissionsOk == true

                    if (allOk) {
                        Button(
                            onClick = { onTestFinished(true) },
                            modifier = Modifier.focusRequester(focusRequester)
                        ) {
                            Text(text = "Weiter")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NasInfoCard(state: NasConnectionTestUiState) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "NAS-Konfiguration", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Name: ${state.nasName}")
            Text(text = "Protokoll: ${state.protocol}")
            Text(text = "Adresse: ${state.address}:${state.port}")
            Text(text = "Benutzer: ${state.username}")
        }
    }
}

@Composable
private fun TestResultRow(label: String, ok: Boolean?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge
        )
        val text = when (ok) {
            true -> "OK"
            false -> "Fehler"
            null -> "–"
        }
        val color = when (ok) {
            true -> Color(0xFF2E7D32)
            false -> Color(0xFFC62828)
            null -> Color(0xFF9E9E9E)
        }
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun LoadingState(
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(modifier = Modifier.height(24.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFC62828)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.focusRequester(remember { FocusRequester() })
        ) {
            Text(text = "Wiederholen")
        }
    }
}

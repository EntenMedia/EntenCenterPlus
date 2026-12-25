package de.entencenter.mobile.ui.nas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entencenter.core.network.nas.ConnectionTestState
import de.entencenter.core.network.nas.NasConfig
import kotlinx.coroutines.launch

data class TestStepResult(
    val step: TestStep,
    val status: StepStatus,
    val message: String
)

enum class TestStep(val label: String, val description: String) {
    REACHABILITY("Erreichbarkeit", "Prüfe, ob das NAS im Netzwerk erreichbar ist."),
    LOGIN("Anmeldung", "Prüfe die Anmeldeinformationen für das NAS."),
    PERMISSIONS("Rechteprüfung", "Prüfe Lese- und Schreibrechte auf dem NAS.")
}

enum class StepStatus { PENDING, RUNNING, SUCCESS, FAILURE }

@Composable
fun NasConnectionTestScreen(
    nasConfig: NasConfig,
    onFinished: () -> Unit = {},
    onBack: () -> Unit = {},
    viewModel: NasViewModel = hiltViewModel()
) {
    val testState by viewModel.testState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Verbindungstest") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            Text(
                text = nasConfig.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp)
            )
            Text(
                text = "${nasConfig.host}:${nasConfig.port} (${nasConfig.protocol})",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, bottom = 16.dp)
            )

            Divider(modifier = Modifier.fillMaxWidth())

            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
            ) {
                itemsIndexed(testState.stepResults) { index, result ->
                    TestStepRow(
                        step = result.step,
                        status = result.status,
                        message = result.message,
                        isCurrent = index == testState.currentStepIndex && testState.isTesting
                    )
                }
            }

            if (testState.isTesting) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }
            }

            testState.errorMessage?.let { error ->
                ErrorCard(
                    message = error,
                    onRetry = { scope.launch { viewModel.testConnection(nasConfig) } }
                )
            }

            if (testState.success) {
                SuccessCard(
                    message = "Die Verbindung zum NAS wurde erfolgreich getestet.",
                    onContinue = { onFinished() }
                )
            }

            if (!testState.isTesting && testState.stepResults.isEmpty() && testState.errorMessage == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = { scope.launch { viewModel.testConnection(nasConfig) } },
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("Verbindungstest starten")
                    }
                }
            }
        }
    }
}

@Composable
private fun TestStepRow(
    step: TestStep,
    status: StepStatus,
    message: String,
    isCurrent: Boolean
) {
    val icon = when (status) {
        StepStatus.PENDING -> Icons.Default.HourglassEmpty
        StepStatus.RUNNING -> Icons.Default.HourglassEmpty
        StepStatus.SUCCESS -> Icons.Default.CheckCircle
        StepStatus.FAILURE -> Icons.Default.Error
    }
    val color = when (status) {
        StepStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
        StepStatus.RUNNING -> MaterialTheme.colorScheme.primary
        StepStatus.SUCCESS -> MaterialTheme.colorScheme.primary
        StepStatus.FAILURE -> MaterialTheme.colorScheme.error
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = step.label,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) color else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = androidx.compose.foundation.layout.Overflow.Ellipsis
            )
        }
        if (status == StepStatus.RUNNING) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Fehler beim Verbindungstest",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetry) {
                Text("Wiederholen")
            }
        }
    }
}

@Composable
private fun SuccessCard(message: String, onContinue: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Verbindungstest erfolgreich",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onContinue) {
                Text("Weiter")
            }
        }
    }
}

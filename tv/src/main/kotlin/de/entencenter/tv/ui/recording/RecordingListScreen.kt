package de.entencenter.tv.ui.recording

import androidx.compose.foundation.border
import androidx.compose.foundation.focus.FocusState
import androidx.compose.foundation.focus.focusable
import androidx.compose.foundation.focus.focusOrder
import androidx.compose.foundation.focus.focusState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.runtime.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.CenterAlignedTopAppBar
import androidx.tv.material3.Scaffold
import de.entencenter.tv.ui.recording.Recording
import de.entencenter.tv.ui.recording.RecordingViewModel
import de.entencenter.tv.ui.recording.RecordingViewModel.UiState as RecordingListUiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecordingListScreen(
    viewModel: RecordingViewModel = hiltViewModel(),
    onRecordingPlayed: (Recording) -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Aufnahmen",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is RecordingListUiState.Loading -> {
                    LoadingState(onRetry = { viewModel.loadRecordings() })
                }
                is RecordingListUiState.Error -> {
                    ErrorState(
                        message = state.error ?: "Unbekannter Fehler",
                        onRetry = { viewModel.loadRecordings() }
                    )
                }
                is RecordingListUiState.Success -> {
                    if (state.recordings.isEmpty()) {
                        EmptyState(
                            title = "Keine Aufnahmen",
                            description = "Es liegen noch keine Aufnahmen auf dem NAS vor.",
                            onAction = { viewModel.loadRecordings() }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacingBy(16.dp)
                        ) {
                            items(
                                items = state.recordings,
                                key = { it.id }
                            ) { recording ->
                                RecordingItem(
                                    recording = recording,
                                    onPlay = {
                                        viewModel.playRecording(recording)
                                        onRecordingPlayed(recording)
                                    },
                                    onDelete = {
                                        scope.launch {
                                            viewModel.deleteRecording(recording.id)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordingItem(
    recording: Recording,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dateFormat = remember(context) { SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN) }
    val timeFormat = remember(context) { SimpleDateFormat("HH:mm", Locale.GERMAN) }

    val startDate = Date(recording.startTime)
    val endDate = Date(recording.endTime)
    val focusState = remember { FocusState() }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .focusState(focusState)
            .focusable()
            .focusOrder()
            .border(
                width = if (focusState.focused) 2.dp else 0.dp,
                color = Color(0xFF03A9F4),
                shape = MaterialTheme.shapes.medium
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = recording.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${recording.channelName ?: "Unbekannter Sender"} • ${dateFormat.format(startDate)} ${timeFormat.format(startDate)}–${timeFormat.format(endDate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Dauer: ${formatDuration(recording.durationMs)} • Größe: ${formatSize(recording.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.padding(start = 16.dp)
            ) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier.width(120.dp)
                ) {
                    Text(text = "Wiedergabe")
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = onDelete,
                    modifier = Modifier.width(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(text = "Löschen")
                }
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.GERMAN, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.GERMAN, "%02d:%02d", minutes, seconds)
    }
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.GERMAN, "%.2f KB", bytes / 1024.0)
        bytes < 1024L * 1024 * 1024 -> String.format(Locale.GERMAN, "%.2f MB", bytes / (1024.0 * 1024))
        else -> String.format(Locale.GERMAN, "%.2f GB", bytes / (1024.0 * 1024 * 1024))
    }
}

@Composable
private fun EmptyState(title: String, description: String, onAction: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onAction) {
            Text(text = "Erneut versuchen")
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Fehler",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(text = "Erneut versuchen")
        }
    }
}

@Composable
private fun LoadingState(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Wird geladen...",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(text = "Erneut versuchen")
        }
    }
}

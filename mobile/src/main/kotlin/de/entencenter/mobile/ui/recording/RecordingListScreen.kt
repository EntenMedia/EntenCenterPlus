package de.entencenter.mobile.ui.recording

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHostController
import androidx.navigation.compose.rememberNavController
import de.entencenter.core.data.model.Recording
import de.entencenter.mobile.ui.recording.viewmodel.RecordingViewModel
import de.entencenter.mobile.ui.common.EmptyState
import de.entencenter.mobile.ui.common.ErrorState
import de.entencenter.mobile.ui.common.LoadingState
import de.entencenter.mobile.ui.common.NetworkErrorDialog
import kotlinx.coroutines.flow.collectAsStateWithLifecycle

sealed class RecordingListUiState {
    object Loading : RecordingListUiState()
    data class Error(val message: String) : RecordingListUiState()
    data class Success(val recordings: List<Recording>) : RecordingListUiState()
}

@Composable
fun RecordingListScreen(
    navController: NavHostController = rememberNavController(),
    viewModel: RecordingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()

    var deleteDialogOpen by remember { mutableStateOf(false) }
    var recordingToDelete: Recording? by remember { mutableStateOf(null) }
    var networkErrorDialogOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Aufnahmen") },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { navController.navigate("recording_quota") }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = "Aufnahmekontingent"
                            )
                        }
                        IconButton(
                            onClick = { navController.navigate("recording_schedule") }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Neue Aufnahme planen"
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = if (uiState is RecordingListUiState.Success && uiState.recordings.isEmpty()) {
            FloatingActionButton(
                onClick = { navController.navigate("recording_schedule") }
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Aufnahme planen")
            }
        } else null
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (uiState) {
                is RecordingListUiState.Loading -> LoadingState()
                is RecordingListUiState.Error -> ErrorState(
                    message = uiState.message,
                    onRetry = { viewModel.loadRecordings() },
                    onSettings = { networkErrorDialogOpen = true }
                )
                is RecordingListUiState.Success -> {
                    if (uiState.recordings.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.Videocam,
                            title = "Noch keine Aufnahmen",
                            description = "Es wurden noch keine Aufnahmen auf dem NAS erstellt.",
                            action = { navController.navigate("recording_schedule") },
                            actionLabel = "Aufnahme planen"
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            items(
                                items = uiState.recordings,
                                key = { it.id }
                            ) { recording ->
                                RecordingItem(
                                    recording = recording,
                                    onPlay = { viewModel.playRecording(recording.id) },
                                    onDelete = {
                                        recordingToDelete = recording
                                        deleteDialogOpen = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (deleteDialogOpen && recordingToDelete != null) {
                ConfirmDeleteDialog(
                    onDismiss = {
                        deleteDialogOpen = false
                        recordingToDelete = null
                    },
                    onConfirm = {
                        val recording = recordingToDelete ?: return@ConfirmDeleteDialog
                        scope.launch {
                            viewModel.deleteRecording(recording.id)
                        }
                        deleteDialogOpen = false
                        recordingToDelete = null
                    },
                    recording = recordingToDelete
                )
            }

            if (networkErrorDialogOpen) {
                NetworkErrorDialog(
                    onDismiss = { networkErrorDialogOpen = false },
                    onRetry = { viewModel.loadRecordings() },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }
        }
    }
}

@Composable
private fun RecordingItem(
    recording: Recording,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clickable { onPlay() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(80.dp, 45.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Default.TV, contentDescription = null)
            }

            Column(
                modifier = Modifier.weight(1f).padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = recording.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatDuration(recording.durationMs)}  •  ${formatSize(recording.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = recording.recordedAt?.toString() ?: "Unbekannt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Aufnahme löschen")
            }
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    recording: Recording?
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "Löschen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Abbrechen")
            }
        },
        title = { Text(text = "Aufnahme löschen?") },
        text = {
            Text(
                text = "Die Aufnahme „${recording?.title ?: ""}“ wird unwiderruflich vom NAS gelöscht."
            )
        }
    )
}

private fun formatDuration(milliseconds: Long?): String {
    val totalSeconds = (milliseconds ?: 0L) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

private fun formatSize(bytes: Long?): String {
    val size = bytes ?: 0L
    return when {
        size < 1024 -> "$size B"
        size < 1024 * 1024 -> "%.1f KB".format(size / 1024.0)
        size < 1024L * 1024 * 1024 -> "%.1f MB".format(size / (1024.0 * 1024))
        else -> "%.1f GB".format(size / (1024.0 * 1024 * 1024))
    }
}

package de.entencenter.mobile.ui.offline

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Chip
import androidx.compose.material3.ChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icons
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

data class OfflineItem(
    val id: String,
    val title: String,
    val mediaType: String,
    val sizeBytes: Long,
    val status: OfflineStatus,
    val lastSyncedMillis: Long? = null
)

enum class OfflineStatus {
    AVAILABLE,
    SYNCING,
    EXPIRED,
    ERROR
}

@Composable
fun OfflineListScreen(viewModel: OfflineViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.error) {
        if (state.error != null) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = state.error ?: "",
                    actionLabel = "OK"
                ) { }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Offline-Inhalte") },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Aktualisieren"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.clearCache() }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Cache leeren"
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        OfflineContent(
            state = state,
            onItemRemove = { viewModel.removeItem(it) },
            onItemRetry = { viewModel.retryItem(it) },
            modifier = Modifier.padding(paddingValues)
        )
    }
}

@Composable
private fun OfflineContent(
    state: OfflineUiState,
    onItemRemove: (String) -> Unit,
    onItemRetry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.isLoading) {
        LocalLoadingState(modifier = modifier.fillMaxSize())
        return
    }

    if (state.error != null) {
        LocalErrorState(
            message = state.error ?: "",
            onRetry = { /* Refresh wird über die Top-App-Bar ausgelöst */ },
            modifier = modifier.fillMaxSize()
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        BufferInfoCard(
            usedBytes = state.bufferUsedBytes,
            limitBytes = state.bufferLimitBytes,
            onClearCache = { /* wird über den FAB gesteuert */ }
        )

        if (state.isOfflineMode) {
            Chip(
                onClick = {},
                label = { Text(text = "Offline-Modus aktiv") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.OfflineBolt,
                        contentDescription = null
                    )
                },
                colors = ChipDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.padding(horizontal = 16.dp, top = 8.dp)
            )
        }

        if (state.items.isEmpty()) {
            LocalEmptyState(
                title = "Keine Offline-Inhalte",
                description = "Inhalte aus der Mediathek können für die Offline-Wiedergabe heruntergeladen werden.",
                modifier = Modifier.fillMaxSize().padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = state.items,
                    key = { it.id }
                ) { item ->
                    OfflineItemRow(
                        item = item,
                        onRemove = { onItemRemove(item.id) },
                        onRetry = { onItemRetry(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BufferInfoCard(
    usedBytes: Long,
    limitBytes: Long,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val percent = if (limitBytes > 0) usedBytes.toFloat() / limitBytes else 0f
    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, top = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "Lokaler Puffer",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${formatBytes(usedBytes)} von ${formatBytes(limitBytes)} verwendet",
                style = MaterialTheme.typography.bodyMedium
            )
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                progress = percent.coerceIn(0f, 1f)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onClearCache) {
                    Text(text = "Cache leeren")
                }
            }
        }
    }
}

@Composable
private fun OfflineItemRow(
    item: OfflineItem,
    onRemove: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (item.mediaType.lowercase()) {
        "video" -> Icons.Default.Videocam
        "audio" -> Icons.Default.MusicNote
        "image" -> Icons.Default.Image
        "document" -> Icons.Default.Description
        else -> Icons.Default.InsertDriveFile
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
            Text(
                text = "${item.mediaType} • ${formatBytes(item.sizeBytes)}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        }
        when (item.status) {
            OfflineStatus.AVAILABLE -> {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Verfügbar",
                    tint = Color.Green
                )
            }
            OfflineStatus.SYNCING -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
            OfflineStatus.EXPIRED -> {
                Icon(
                    imageVector = Icons.Default.EventNote,
                    contentDescription = "Abgelaufen",
                    tint = Color.Red
                )
            }
            OfflineStatus.ERROR -> {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = "Fehler",
                    tint = Color.Red
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onRetry) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Wiederholen"
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Entfernen"
            )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024L * 1024 * 1024 -> "${bytes / 1024 / 1024} MB"
        else -> "${bytes / 1024 / 1024 / 1024} GB"
    }
}

@Composable
private fun LocalLoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Lädt…",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun LocalErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onRetry) {
            Text(text = "Wiederholen")
        }
    }
}

@Composable
private fun LocalEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Inbox,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

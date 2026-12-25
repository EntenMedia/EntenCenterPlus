package de.entencenter.mobile.ui.livetv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenteredCircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Button
import androidx.compose.material3.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import de.entencenter.mobile.ui.livetv.viewmodel.CustomPlaylistViewModel

@Composable
fun CustomPlaylistScreen(
    viewModel: CustomPlaylistViewModel = hiltViewModel(),
    onAddEditRequested: (CustomM3uPlaylist?) -> Unit = {}
) {
    val scaffoldState = rememberScaffoldState()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            scaffoldState.coroutineScope.launch {
                scaffoldState.snackbarHostState.showSnackbar(error)
            }
        }
    }

    Scaffold(
        scaffoldState = scaffoldState,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Eigene M3U-Playlisten"
                    )
                },
                actions = {
                    IconButton(
                        onClick = { onAddEditRequested(null) }
                    ) {
                        Icon(
                            imageVector = androidx.compose.material3.Icons.Default.Add,
                            contentDescription = "Playlist hinzufügen"
                        )
                    }
                }
            )
        },
        floatingActionButton = FloatingActionButton(
            onClick = { onAddEditRequested(null) }
        ) {
            Icon(
                imageVector = androidx.compose.material3.Icons.Default.Add,
                contentDescription = "Playlist hinzufügen"
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.padding(padding)
        ) {
            if (uiState.isLoading && uiState.playlists.isEmpty()) {
                CenteredCircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (uiState.playlists.isEmpty()) {
                EmptyCustomPlaylistState(
                    onAdd = { onAddEditRequested(null) }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(
                        items = uiState.playlists,
                        key = { it.id }
                    ) { playlist ->
                        CustomPlaylistItem(
                            playlist = playlist,
                            onToggleActive = { viewModel.toggleActive(playlist) },
                            onReload = { viewModel.reloadPlaylist(playlist) },
                            onEdit = { onAddEditRequested(playlist) },
                            onDelete = { viewModel.deletePlaylist(playlist) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomPlaylistItem(
    playlist: CustomM3uPlaylist,
    onToggleActive: (CustomM3uPlaylist) -> Unit,
    onReload: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = playlistSubtitle(playlist),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = playlist.isActive,
                    onCheckedChange = { onToggleActive(playlist) },
                    modifier = Modifier.padding(end = 8.dp)
                )

                IconButton(onClick = onReload) {
                    Icon(
                        imageVector = androidx.compose.material3.Icons.Default.Refresh,
                        contentDescription = "Playlist neu laden"
                    )
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = androidx.compose.material3.Icons.Default.Edit,
                        contentDescription = "Bearbeiten"
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = androidx.compose.material3.Icons.Default.Delete,
                        contentDescription = "Löschen"
                    )
                }
            }
        }
    }
}

@Composable
private fun playlistSubtitle(playlist: CustomM3uPlaylist): String {
    val source = if (playlist.url?.isNotEmpty() == true) {
        playlist.url
    } else if (playlist.localFilePath?.isNotEmpty() == true) {
        playlist.localFilePath
    } else {
        "Keine Quelle"
    }
    val status = if (playlist.isActive) "Aktiv" else "Inaktiv"
    val entries = if (playlist.entryCount > 0) "${playlist.entryCount} Sender" else "Keine Sender"
    return "$status • $entries • $source"
}

@Composable
private fun EmptyCustomPlaylistState(onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = androidx.compose.material3.Icons.Default.PlayList,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Noch keine eigenen M3U-Playlisten",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Füge eine Playlist per URL oder lokaler Datei hinzu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onAdd) {
            Text(text = "Playlist hinzufügen")
        }
    }
}

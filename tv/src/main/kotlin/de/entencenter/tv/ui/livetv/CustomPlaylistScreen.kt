package de.entencenter.tv.ui.livetv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Role
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.SharingStarted
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist

data class CustomPlaylistUiState(
    val playlists: List<CustomM3uPlaylist> = emptyList(),
    val error: String? = null
)

class CustomPlaylistViewModel : ViewModel() {

    private val _playlists = MutableStateFlow<List<CustomM3uPlaylist>>(emptyList())
    val uiState: StateFlow<CustomPlaylistUiState> = _playlists
        .map { CustomPlaylistUiState(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CustomPlaylistUiState(emptyList())
        )

    fun togglePlaylistActive(id: String) {
        _playlists.update { current ->
            current.map { playlist ->
                if (playlist.id == id) playlist.copy(isActive = !playlist.isActive) else playlist
            }
        }
    }

    fun refreshPlaylist(id: String) {
        _playlists.update { current ->
            current.map { playlist ->
                if (playlist.id == id) playlist.copy() else playlist
            }
        }
    }

    fun removePlaylist(id: String) {
        _playlists.update { current ->
            current.filter { playlist -> playlist.id != id }
        }
    }
}

@Composable
fun CustomPlaylistScreen(
    navController: NavHostController,
) {
    val viewModel: CustomPlaylistViewModel = remember { CustomPlaylistViewModel() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playlists = uiState.playlists
    val scope = rememberCoroutineScope()
    val scaffoldState = rememberScaffoldState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var playlistToDelete by remember { mutableStateOf<CustomM3uPlaylist?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        scaffoldState = scaffoldState,
        topBar = {
            TopAppBar(
                title = { Text(text = "Eigene M3U-Playlisten") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                actions = {
                    Button(onClick = { navController.navigate("custom_playlist_editor") }) {
                        Text(text = "Hinzufügen")
                    }
                }
            )
        }
    ) {
        if (playlists.isEmpty()) {
            EmptyPlaylistState(
                onAdd = { navController.navigate("custom_playlist_editor") },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 80.dp)
            ) {
                item {
                    Text(
                        text = "${playlists.size} Playliste${if (playlists.size != 1) "n" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistRow(
                        playlist = playlist,
                        modifier = Modifier.fillMaxWidth(),
                        onEdit = {
                            navController.navigate("custom_playlist_editor/${playlist.id}")
                        },
                        onToggleActive = {
                            viewModel.togglePlaylistActive(playlist.id)
                            scope.launch {
                                scaffoldState.snackbarHostState.showSnackbar(
                                    if (playlist.isActive) "Playliste deaktiviert" else "Playliste aktiviert"
                                )
                            }
                        },
                        onReload = {
                            viewModel.refreshPlaylist(playlist.id)
                            scope.launch {
                                scaffoldState.snackbarHostState.showSnackbar("Playliste wird neu geladen")
                            }
                        },
                        onDelete = {
                            playlistToDelete = playlist
                            showDeleteDialog = true
                        }
                    )
                }
            }
        }
    }

    if (showDeleteDialog && playlistToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                playlistToDelete = null
            },
            title = { Text(text = "Playliste löschen") },
            text = {
                Text(
                    text = "Soll die Playliste \"${playlistToDelete!!.name}\" wirklich gelöscht werden?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removePlaylist(playlistToDelete!!.id)
                        showDeleteDialog = false
                        playlistToDelete = null
                    }
                ) {
                    Text(text = "Löschen")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        playlistToDelete = null
                    }
                ) {
                    Text(text = "Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun EmptyPlaylistState(
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Noch keine eigenen M3U-Playlisten vorhanden",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onAdd) {
            Text(text = "Playlist hinzufügen")
        }
    }
}

@Composable
private fun PlaylistRow(
    playlist: CustomM3uPlaylist,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onReload: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = playlist.isActive
    val source = playlist.url ?: playlist.localFilePath ?: "Keine Quelle"

    Card(
        modifier = modifier
            .padding(vertical = 8.dp)
            .clickable(enabled = true, onClick = onEdit, role = Role.Button)
            .focusable(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .focusable()
        ) {
            Box(
                modifier = Modifier.size(48.dp).align(Alignment.CenterVertically),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "M3U",
                    color = Color(0xFF03A9F4),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
            ) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = source,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isActive) "Aktiv" else "Inaktiv",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isActive) Color(0xFF4CAF50) else Color(0xFF9E9E9E)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onToggleActive) {
                    Text(text = if (isActive) "Aus" else "An")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onReload) {
                    Text(text = "Neu laden")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onEdit) {
                    Text(text = "Bearbeiten")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onDelete) {
                    Text(text = "Löschen")
                }
            }
        }
    }
}

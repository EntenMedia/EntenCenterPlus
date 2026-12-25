package de.entencenter.mobile.ui.livetv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.GridCells
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icons
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetValue
import androidx.compose.material3.Row
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Spacer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextOverflow
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.dp
import androidx.compose.ui.window.calculateWindowSizeClass
import androidx.compose.ui.window.WindowWidthSizeClass
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.collectAsStateWithLifecycle
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.mobile.theme.MobileTheme
import de.entencenter.mobile.ui.livetv.viewmodel.LiveTvViewModel

sealed class LiveTvScreenUiState {
    object Loading : LiveTvScreenUiState()
    data class Error(val message: String) : LiveTvScreenUiState()
    data class Success(val channels: List<Channel>, val selectedChannel: Channel? = null) : LiveTvScreenUiState()
}

class LiveTvActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MobileTheme {
                LiveTvScreen()
            }
        }
    }
}

@Composable
fun LiveTvScreen(viewModel: LiveTvViewModel = hiltViewModel()) {
    val windowSizeClass = calculateWindowSizeClass()
    val isTablet = windowSizeClass.widthSizeClass == WindowWidthSizeClass.LARGE ||
        windowSizeClass.widthSizeClass == WindowWidthSizeClass.EXPANDED

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedChannel = if (uiState is LiveTvScreenUiState.Success) uiState.selectedChannel else null

    var showAddPlaylistDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var playlistUrl by remember { mutableStateOf("") }
    var playlistFilePath by remember { mutableStateOf("") }
    var bottomSheetChannel by remember { mutableStateOf<Channel?>(null) }

    LaunchedEffect(selectedChannel) {
        bottomSheetChannel = selectedChannel
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text(text = "Live-TV") },
                actions = {
                    IconButton(onClick = { viewModel.loadChannels() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Senderliste aktualisieren"
                        )
                    }
                }
            )
        },
        floatingActionButton = if (isTablet) {
            FloatingActionButton(
                onClick = { showAddPlaylistDialog = true }
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Eigene M3U-Playlist hinzufügen"
                )
            }
        } else null
    ) { padding ->
        val content = Modifier.padding(padding)

        Box(modifier = content.fillMaxSize()) {
            when (val state = uiState) {
                is LiveTvScreenUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                }
                is LiveTvScreenUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Fehler beim Laden der Sender: ${state.message}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is LiveTvScreenUiState.Success -> {
                    if (state.channels.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Keine Sender verfügbar",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    } else if (isTablet) {
                        ChannelGridScreen(
                            channels = state.channels,
                            onChannelClick = { viewModel.selectChannel(it) },
                            onToggleHidden = { viewModel.toggleHidden(it.id) },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        ChannelListScreen(
                            channels = state.channels,
                            onChannelClick = { viewModel.selectChannel(it) },
                            onToggleHidden = { viewModel.toggleHidden(it.id) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            bottomSheetChannel?.let { channel ->
                ModalBottomSheet(
                    onDismissRequest = { bottomSheetChannel = null },
                    sheetState = rememberModalBottomSheetState(initialValue = ModalBottomSheetValue.Expanded),
                    sheetContent = {
                        EpgBottomSheetContent(
                            channel = channel,
                            onDismiss = { bottomSheetChannel = null }
                        )
                    }
                ) {
                    Box(Modifier.fillMaxSize())
                }
            }
        }
    }

    if (showAddPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showAddPlaylistDialog = false },
            title = { Text(text = "Eigene M3U-Playlist hinzufügen") },
            text = {
                Column(
                    modifier = Modifier.width(320.dp)
                ) {
                    TextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        label = { Text(text = "Name") },
                        singleLine = true
                    )
                    TextField(
                        value = playlistUrl,
                        onValueChange = { playlistUrl = it },
                        label = { Text(text = "URL (optional)") },
                        singleLine = true
                    )
                    TextField(
                        value = playlistFilePath,
                        onValueChange = { playlistFilePath = it },
                        label = { Text(text = "Dateipfad (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addCustomPlaylist(
                        name = playlistName,
                        url = if (playlistUrl.isNotBlank()) playlistUrl else null,
                        filePath = if (playlistFilePath.isNotBlank()) playlistFilePath else null
                    )
                    showAddPlaylistDialog = false
                }) {
                    Text(text = "Hinzufügen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPlaylistDialog = false }) {
                    Text(text = "Abbrechen")
                }
            }
        )
    }
}

@Composable
fun ChannelGridScreen(
    channels: List<Channel>,
    onChannelClick: (Channel) -> Unit,
    onToggleHidden: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(channels, key = { it.id }) { channel ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .clickable { onChannelClick(channel) }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = { onToggleHidden(channel.id) }) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Sender ausblenden"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelListScreen(
    channels: List<Channel>,
    onChannelClick: (Channel) -> Unit,
    onToggleHidden: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(channels, key = { it.id }) { channel ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onChannelClick(channel) }
            ) {
                Card(
                    modifier = Modifier
                        .width(56.dp)
                        .height(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onToggleHidden(channel.id) }) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Sender ausblenden"
                    )
                }
            }
            Divider()
        }
    }
}

@Composable
fun EpgBottomSheetContent(
    channel: Channel,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = channel.name,
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = "Sender-ID: ${channel.id}",
            style = MaterialTheme.typography.bodyMedium
        )
        Divider()
        Text(
            text = "Programm",
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Aktuell:",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Keine EPG-Daten verfügbar",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nächstes:",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "–",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Button(onClick = onDismiss) {
            Text(text = "Schließen")
        }
    }
}

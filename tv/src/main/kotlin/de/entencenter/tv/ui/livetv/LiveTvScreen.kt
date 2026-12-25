package de.entencenter.tv.ui.livetv

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.tv.ui.livetv.component.ChannelCard
import de.entencenter.tv.ui.livetv.viewmodel.LiveTvViewModel
import de.entencenter.tv.ui.player.PlayerActivity
import kotlinx.coroutines.flow.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun EpgOverlay(
    channel: Channel,
    currentProgram: Program,
    nextProgram: Program? = null,
    onClose: () -> Unit,
    onPlay: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer, roundedCornerShape = RoundedCornerShape(16.dp))
            .padding(24.dp)
    ) {
        Text(
            text = channel.name,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "${currentProgram.title} • ${currentProgram.startTime} - ${currentProgram.endTime}",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        nextProgram?.let {
            Text(
                text = "Nächste: ${it.title} • ${it.startTime}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth()
        ) {
            TextButton(onClick = onClose) {
                Text(text = "Schließen")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = onPlay) {
                Text(text = "Wiedergeben")
            }
        }
    }
}

@Composable
fun LiveTvScreen(
    viewModel: LiveTvViewModel = hiltViewModel(),
    onChannelSelected: (Channel) -> Unit = {},
    onProviderLogin: (String) -> Unit = {},
    onCustomPlaylist: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val epgVisible by remember { mutableStateOf(false) }
    val selectedChannel by remember { mutableStateOf<Channel?>(null) }
    val currentProgram by remember { mutableStateOf<Program?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadChannels()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = "Live-TV")
                },
                actions = {
                    IconButton(onClick = { onCustomPlaylist() }) {
                        Icon(
                            imageVector = Icons.Default.PlayList,
                            contentDescription = "Playlisten verwalten"
                        )
                    }
                    IconButton(onClick = { /* Einstellungen öffnen */ }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Einstellungen"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) {
            if (uiState.isLoading && uiState.channels.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp)
                    )
                }
            } else if (uiState.channels.isEmpty() && uiState.error != null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Fehler: ${uiState.error}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.errorContainer
                    )
                }
            } else {
                Text(
                    text = "Senderübersicht",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, top = 8.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.titleMedium
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, bottom = 16.dp)
                ) {
                    items(
                        items = uiState.channels,
                        key = { it.id }
                    ) { channel ->
                        ChannelCard(
                            channel = channel,
                            isSelected = selectedChannel?.id == channel.id,
                            onClick = {
                                selectedChannel = channel
                                currentProgram = uiState.currentProgram
                                epgVisible = true
                                onChannelSelected(channel)
                            },
                            onToggleHidden = { hidden ->
                                scope.launch {
                                    viewModel.toggleChannelHidden(channel)
                                }
                            },
                            onFocusChanged = { hasFocus ->
                                if (hasFocus) {
                                    currentProgram = uiState.currentProgram
                                }
                            }
                        )
                    }
                }
            }

            if (epgVisible && selectedChannel != null && currentProgram != null) {
                EpgOverlay(
                    channel = selectedChannel!!,
                    currentProgram = currentProgram!!,
                    nextProgram = null,
                    onClose = {
                        epgVisible = false
                        selectedChannel = null
                        currentProgram = null
                    },
                    onPlay = {
                        onChannelSelected(selectedChannel!!)
                        epgVisible = false
                        selectedChannel = null
                        currentProgram = null
                    }
                )
            }
        }
    }
}

class LiveTvScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LiveTvScreen(
                onChannelSelected = { channel ->
                    val intent = Intent(this, PlayerActivity::class.java)
                    intent.putExtra("channel_id", channel.id)
                    intent.putExtra("channel_title", channel.name)
                    startActivity(intent)
                },
                onProviderLogin = { providerId ->
                    Toast.makeText(this, "Anmeldung für $providerId wird vorbereitet", Toast.LENGTH_SHORT).show()
                },
                onCustomPlaylist = {
                    Toast.makeText(this, "Playlisten werden geladen", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

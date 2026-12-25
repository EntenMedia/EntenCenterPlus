package de.entencenter.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.Program
import de.entencenter.core.data.repository.EntenCenterRepository

@Composable
fun LiveTvScreen(
    repository: EntenCenterRepository,
    onPlay: (PlayerRequest) -> Unit,
    onMessage: (String) -> Unit
) {
    val channels by repository.channels.collectAsState()
    val settings by repository.settings.collectAsState()

    var selectedProvider by remember { mutableStateOf("all") }
    var showM3uDialog by remember { mutableStateOf(false) }

    val visibleChannels = remember(channels, selectedProvider, settings.showHiddenChannels) {
        channels
            .filter { selectedProvider == "all" || it.providerId == selectedProvider }
            .filter { settings.showHiddenChannels || !it.isHidden }
            .sortedBy { it.position }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showM3uDialog = true },
                modifier = Modifier.testTag("add_m3u_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "M3U-Playlist hinzufügen")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Live-TV & EPG",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${visibleChannels.size} Sender verfügbar · Tippen zum Streamen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(repository.providers, key = { it.id }) { provider ->
                        FilterChip(
                            selected = selectedProvider == provider.id,
                            onClick = { selectedProvider = provider.id },
                            label = { Text(provider.name) },
                            modifier = Modifier.testTag("provider_${provider.id}")
                        )
                    }
                }
            }

            if (visibleChannels.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(40.dp))
                            Text("Keine Sender in dieser Auswahl", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tippen Sie auf +, um eine eigene M3U-Playlist zu importieren.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(visibleChannels, key = { it.id }) { channel ->
                    val program = repository.currentProgramFor(channel.id)
                    ChannelRowCard(
                        channel = channel,
                        program = program,
                        onPlay = {
                            onPlay(
                                PlayerRequest(
                                    title = channel.name,
                                    subtitle = program?.title ?: channel.group ?: "Live-TV",
                                    streamUrl = channel.streamReference.uri,
                                    isLive = true
                                )
                            )
                        },
                        onToggleHidden = {
                            repository.toggleChannelHidden(channel.id)
                            onMessage(if (channel.isHidden) "Sender eingeblendet" else "Sender ausgeblendet")
                        }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }

    if (showM3uDialog) {
        var m3uText by remember {
            mutableStateOf(
                """
                #EXTM3U
                #EXTINF:-1 group-title="Nachrichten",DW Deutsch
                https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8
                """.trimIndent()
            )
        }
        AlertDialog(
            onDismissRequest = { showM3uDialog = false },
            title = { Text("M3U-Playlist importieren") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Fügen Sie #EXTM3U-Einträge ein. Die Sender erscheinen unter „Eigene M3U“.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = m3uText,
                        onValueChange = { m3uText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .testTag("m3u_input"),
                        placeholder = { Text("#EXTM3U\n#EXTINF:-1,Sendername\nhttps://…") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = repository.importM3uPlaylist(m3uText)
                        showM3uDialog = false
                        selectedProvider = "custom_m3u"
                        onMessage(
                            if (added > 0) "$added Sender importiert"
                            else "Keine gültigen Einträge gefunden"
                        )
                    },
                    modifier = Modifier.testTag("confirm_m3u_import")
                ) {
                    Text("Importieren")
                }
            },
            dismissButton = {
                TextButton(onClick = { showM3uDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun ChannelRowCard(
    channel: Channel,
    program: Program?,
    onPlay: () -> Unit,
    onToggleHidden: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = channel.name.take(3).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = program?.title ?: channel.group ?: "Live-Stream",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                IconButton(onClick = onToggleHidden) {
                    Icon(
                        imageVector = if (channel.isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (channel.isHidden) "Sender einblenden" else "Sender ausblenden"
                    )
                }
                IconButton(onClick = onPlay) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Sender starten",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (program != null) {
                LinearProgressIndicator(
                    progress = { (program.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

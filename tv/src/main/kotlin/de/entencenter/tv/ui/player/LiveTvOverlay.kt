package de.entencenter.tv.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.TvItem
import de.entencenter.core.data.model.Channel
import de.entencenter.core.data.model.EpgProgram

@Composable
fun LiveTvOverlay(
    channels: List<Channel>,
    selectedChannel: Channel?,
    epgProgram: EpgProgram?,
    isLoading: Boolean,
    onChannelSelected: (Channel) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xDD000000))
    ) {
        Text(
            text = "Senderliste & EPG",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.CenterHorizontally)
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Senderliste (links)
            Column(
                modifier = Modifier
                    .width(340.dp)
                    .padding(bottom = 16.dp)
            ) {
                if (isLoading) {
                    Text(
                        text = "Sender werden geladen…",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                } else if (channels.isEmpty()) {
                    Text(
                        text = "Keine Sender verfügbar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB0B0B0),
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = channels,
                            key = { it.id }
                        ) { channel ->
                            val isSelected = channel.id == selectedChannel?.id
                            TvItem(
                                selected = isSelected,
                                onClick = { onChannelSelected(channel) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = channel.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isSelected) Color.White else Color(0xFFE0E0E0),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            VerticalDivider(modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp))

            // EPG-Details (rechts)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                selectedChannel?.let { channel ->
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    epgProgram?.let { program ->
                        Text(
                            text = program.title,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = "${program.startTime} – ${program.endTime}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB0B0B0)
                            )
                        }

                        LinearProgressIndicator(
                            progress = program.progress.coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        )

                        program.nextProgramTitle?.let { nextTitle ->
                            Text(
                                text = "Nächste Sendung: $nextTitle",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }
                    } ?: run {
                        Text(
                            text = "Keine EPG-Daten verfügbar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB0B0B0),
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }

                    Button(
                        onClick = { onChannelSelected(channel) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Sender wählen")
                    }
                } ?: run {
                    Text(
                        text = "Kein Sender ausgewählt",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB0B0B0)
                    )
                }
            }
        }

        Text(
            text = "OK: Sender wählen   Zurück: Overlay schließen",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF888888),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.CenterHorizontally)
        )
    }
}

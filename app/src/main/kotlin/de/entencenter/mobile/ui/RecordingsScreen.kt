package de.entencenter.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.RecordingStatus
import de.entencenter.core.data.repository.EntenCenterRepository

@Composable
fun RecordingsScreen(
    repository: EntenCenterRepository,
    onMessage: (String) -> Unit
) {
    val recordings by repository.recordings.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    val usedMb = recordings.sumOf { it.sizeMb }
    val quotaMb = 250_000
    val usageFraction = (usedMb.toFloat() / quotaMb.toFloat()).coerceIn(0f, 1f)

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("schedule_recording_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Aufnahme planen")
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
                Text("Aufnahmen", style = MaterialTheme.typography.headlineMedium)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Speicherkontingent (NAS)", style = MaterialTheme.typography.titleMedium)
                        LinearProgressIndicator(
                            progress = { usageFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = String.format("%.1f GB von %.0f GB verwendet · Aufbewahrung: 30 Tage", usedMb / 1024f, quotaMb / 1024f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(recordings, key = { it.id }) { rec ->
                val badgeColor = when (rec.status) {
                    RecordingStatus.RECORDING -> MaterialTheme.colorScheme.errorContainer
                    RecordingStatus.COMPLETED -> MaterialTheme.colorScheme.tertiaryContainer
                    RecordingStatus.SCHEDULED -> MaterialTheme.colorScheme.primaryContainer
                    RecordingStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                }
                val badgeText = when (rec.status) {
                    RecordingStatus.RECORDING -> MaterialTheme.colorScheme.onErrorContainer
                    RecordingStatus.COMPLETED -> MaterialTheme.colorScheme.onTertiaryContainer
                    RecordingStatus.SCHEDULED -> MaterialTheme.colorScheme.onPrimaryContainer
                    RecordingStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            tint = if (rec.status == RecordingStatus.RECORDING) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(rec.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${rec.channelName} · ${rec.durationMinutes} Min · ${rec.quality}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(color = badgeColor, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = rec.status.label + if (rec.sizeMb > 0) " · ${rec.sizeMb} MB" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        IconButton(onClick = {
                            repository.deleteRecording(rec.id)
                            onMessage("Aufnahme gelöscht")
                        }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Aufnahme löschen")
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var channelName by remember { mutableStateOf("Das Erste HD") }
        var duration by remember { mutableStateOf("60") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Neue Aufnahme planen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Sendungstitel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = channelName,
                        onValueChange = { channelName = it },
                        label = { Text("Sender") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Dauer (Minuten)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    repository.scheduleRecording(
                        channelName = channelName.ifBlank { "Das Erste HD" },
                        title = title.ifBlank { "Geplante Aufnahme" },
                        durationMinutes = duration.toIntOrNull() ?: 60,
                        quality = "Full HD 1080p"
                    )
                    showAddDialog = false
                    onMessage("Aufnahme auf dem NAS geplant")
                }) {
                    Text("Speichern")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Abbrechen") }
            }
        )
    }
}

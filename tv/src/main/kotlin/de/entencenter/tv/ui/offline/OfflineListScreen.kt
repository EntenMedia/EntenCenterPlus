package de.entencenter.tv.ui.offline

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.Scaffold
import androidx.tv.material3.TopAppBar
import de.entencenter.core.data.model.CachedMediaItem
import de.entencenter.tv.ui.common.EmptyState
import de.entencenter.tv.ui.common.ErrorState
import de.entencenter.tv.ui.common.LoadingState
import de.entencenter.tv.ui.player.component.OverscanSafeContainer

@Composable
fun OfflineListScreen(
    viewModel: OfflineViewModel,
    onItemClick: (CachedMediaItem) -> Unit = {},
    onNavigateUp: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = "Offline-Inhalte & Puffer") },
                navigationIcon = {
                    Button(onClick = onNavigateUp) {
                        Text(text = "Zurück")
                    }
                },
                actions = {
                    Button(onClick = { viewModel.refresh() }) {
                        Text(text = "Aktualisieren")
                    }
                }
            )
        }
    ) { paddingValues ->
        OverscanSafeContainer(
            modifier = Modifier.padding(paddingValues)
        ) {
            if (uiState.isLoading) {
                LoadingState()
            } else if (uiState.error != null) {
                ErrorState(
                    message = uiState.error ?: "Unbekannter Fehler",
                    onRetry = { viewModel.refresh() }
                )
            } else if (uiState.items.isEmpty()) {
                EmptyState(
                    title = "Keine Offline-Inhalte",
                    description = "Es liegen derzeit keine heruntergeladenen oder gepufferten Inhalte vor."
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = paddingValues
                    ) {
                        items(
                            items = uiState.items,
                            key = { it.id.toString() }
                        ) { item ->
                            OfflineItemCard(
                                item = item,
                                onClick = { onItemClick(item) },
                                onDelete = { viewModel.removeOfflineItem(item) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun OfflineItemCard(
    item: CachedMediaItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = "📼",
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Gepuffert",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = {
                    onDelete()
                }
            ) {
                Text(text = "Löschen")
            }
        }
    }
}

package de.entencenter.mobile.ui.mediathek

import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entencenter.core.data.model.MediaItem
import de.entencenter.mobile.ui.mediathek.component.MediaItemCard
import de.entencenter.mobile.ui.mediathek.viewmodel.WatchlistViewModel
import de.entencenter.mobile.theme.MobileTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    viewModel: WatchlistViewModel = hiltViewModel(),
    onItemClick: (MediaItem) -> Unit = {},
    onItemRemove: (MediaItem) -> Unit = {}
) {
    val context = LocalContext.current
    val isTablet = context.resources.configuration.screenWidthDp >= 600
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.error) {
        if (!uiState.error.isNullOrBlank()) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = uiState.error ?: "",
                    duration = SnackbarDuration.Long
                )
            }
        }
    }

    MobileTheme {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Watchlist",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.mediumTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    actions = {
                        IconButton(
                            onClick = { viewModel.refresh() },
                            enabled = !uiState.isLoading
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Watchlist aktualisieren"
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                if (uiState.isLoading && uiState.items.isEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (uiState.items.isEmpty()) {
                    EmptyWatchlist()
                } else if (isTablet) {
                    WatchlistGrid(
                        items = uiState.items,
                        onItemClick = onItemClick,
                        onItemRemove = onItemRemove,
                        viewModel = viewModel
                    )
                } else {
                    WatchlistList(
                        items = uiState.items,
                        onItemClick = onItemClick,
                        onItemRemove = onItemRemove,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWatchlist() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.BookmarkRemove,
            contentDescription = "Leere Watchlist",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.size(16.dp))
        Text(
            text = "Deine Watchlist ist leer",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = "Füge Filme und Serien über die Mediathek zu deiner Merkliste hinzu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WatchlistList(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    onItemRemove: (MediaItem) -> Unit,
    viewModel: WatchlistViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            items = items,
            key = { item -> item.id }
        ) { item ->
            MediaItemCard(
                item = item,
                onClick = { onItemClick(item) },
                onWatchlistToggle = {
                    viewModel.removeFromWatchlist(item.id)
                    onItemRemove(item)
                },
                isWatchlisted = true
            )
        }
    }
}

@Composable
private fun WatchlistGrid(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    onItemRemove: (MediaItem) -> Unit,
    viewModel: WatchlistViewModel
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 220.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        gridItems(
            items = items,
            key = { item -> item.id }
        ) { item ->
            MediaItemCard(
                item = item,
                onClick = { onItemClick(item) },
                onWatchlistToggle = {
                    viewModel.removeFromWatchlist(item.id)
                    onItemRemove(item)
                },
                isWatchlisted = true
            )
        }
    }
}

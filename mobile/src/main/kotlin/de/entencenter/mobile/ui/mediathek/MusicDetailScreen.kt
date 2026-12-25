package de.entencenter.mobile.ui.mediathek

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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.OptIn
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.MediaItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicDetailScreen(
    mediaItem: MediaItem,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isWatchlisted by remember { mutableStateOf(mediaItem.isWatchlisted) }
    var isFavorite by remember { mutableStateOf(mediaItem.isFavorite) }
    var isSeen by remember { mutableStateOf(mediaItem.isSeen) }
    var userRating by remember { mutableStateOf(mediaItem.myRating?.toFloat() ?: 0f) }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = modifier
                .padding(padding)
                .fillMaxWidth()
        ) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                title = {
                    Text(
                        text = mediaItem.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp)
            ) {
                item {
                    MusicHeader(mediaItem = mediaItem)
                }

                item {
                    MusicActions(
                        mediaItem = mediaItem,
                        isWatchlisted = isWatchlisted,
                        isFavorite = isFavorite,
                        isSeen = isSeen,
                        userRating = userRating,
                        onWatchlistToggle = {
                            isWatchlisted = !isWatchlisted
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isWatchlisted) "Zur Watchlist hinzugefügt" else "Aus der Watchlist entfernt"
                                )
                            }
                        },
                        onFavoriteToggle = {
                            isFavorite = !isFavorite
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isFavorite) "Zu Favoriten hinzugefügt" else "Aus Favoriten entfernt"
                                )
                            }
                        },
                        onSeenToggle = {
                            isSeen = !isSeen
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isSeen) "Als gesehen markiert" else "Als ungesehen markiert"
                                )
                            }
                        },
                        onRatingChange = { rating ->
                            userRating = rating
                            scope.launch {
                                snackbarHostState.showSnackbar("Bewertung: $rating Sterne")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicHeader(
    mediaItem: MediaItem,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = mediaItem.displayTitle,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Musikdetail",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MusicActions(
    mediaItem: MediaItem,
    isWatchlisted: Boolean,
    isFavorite: Boolean,
    isSeen: Boolean,
    userRating: Float,
    onWatchlistToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onSeenToggle: () -> Unit,
    onRatingChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                checked = isWatchlisted,
                onCheckedChange = { onWatchlistToggle() },
                label = { Text("Watchlist") }
            )
            AssistChip(
                checked = isFavorite,
                onCheckedChange = { onFavoriteToggle() },
                label = { Text("Favorit") }
            )
            AssistChip(
                checked = isSeen,
                onCheckedChange = { onSeenToggle() },
                label = { Text("Gesehen") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Deine Bewertung",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(5) { index ->
                val starValue = (index + 1).toFloat()
                IconButton(
                    onClick = { onRatingChange(starValue) }
                ) {
                    Icon(
                        imageVector = if (index < userRating.roundToInt()) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        tint = if (index < userRating.roundToInt()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

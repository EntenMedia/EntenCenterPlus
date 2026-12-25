package de.entencenter.mobile.ui.mediathek

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.image.AsyncImage
import androidx.compose.foundation.image.rememberAsyncImagePainter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import de.entencenter.core.data.image.CoverLoader
import de.entencenter.core.data.model.*
import de.entencenter.core.data.repository.RatingRepository
import de.entencenter.core.data.repository.WatchlistRepository

@Composable
fun MovieDetailScreen(
    mediaItem: MediaItem,
    watchlistRepository: WatchlistRepository,
    ratingRepository: RatingRepository,
    onPlay: (MediaItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val isTv = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

    val metadata = mediaItem.metadata
    val fsk = metadata?.fskRating ?: FskRating.FSK_0
    val genres = metadata?.genres ?: emptyList()
    val releaseYear = metadata?.releaseYear
    val duration = metadata?.durationMinutes
    val studio = metadata?.studio
    val director = metadata?.director
    val cast = metadata?.cast ?: emptyList()
    val overview = metadata?.overview

    var isWatchlisted by remember { mutableStateOf(false) }
    var userRating by remember { mutableStateOf(0f) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(mediaItem.id) {
        scope.launch {
            isWatchlisted = watchlistRepository.isWatchlisted(mediaItem.id)
            userRating = ratingRepository.getRating(mediaItem.id)?.rating ?: 0f
        }
    }

    LaunchedEffect(Unit) {
        if (isTv) {
            scope.launch {
                focusRequester.requestFocus()
            }
        }
    }

    val onToggleWatchlist = {
        scope.launch {
            watchlistRepository.toggle(mediaItem.id, !isWatchlisted)
            isWatchlisted = !isWatchlisted
        }
    }

    val onRatingChange = { rating: Float ->
        scope.launch {
            ratingRepository.save(mediaItem.id, rating)
            userRating = rating
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier.fillMaxWidth(),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ),
            title = {
                Text(
                    text = mediaItem.title,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.focusable(focusRequester = focusRequester)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Zurück"
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isTv) 32.dp else 16.dp)
        ) {
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val contentWidth = with(localDensity) { maxWidth.toDp() }
                    val maxContentWidth = if (contentWidth > 800.dp) 800.dp else contentWidth

                    Column(
                        modifier = Modifier
                            .width(maxContentWidth)
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                CoverImage(
                                    url = mediaItem.coverUrl,
                                    modifier = Modifier
                                        .size(if (isTv) 200.dp else 120.dp, if (isTv) 300.dp else 180.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Button(
                                    onClick = { onPlay(mediaItem) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .focusable(focusRequester = focusRequester)
                                ) {
                                    Text(text = "Abfspielen")
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mediaItem.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                Row(
                                    modifier = Modifier.padding(bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Chip(
                                        label = { Text(text = "FSK ${fsk.value}") },
                                        modifier = Modifier.focusable(focusRequester = focusRequester)
                                    )
                                    releaseYear?.let {
                                        Text(text = " | $it Jahr", modifier = Modifier.padding(horizontal = 4.dp))
                                    }
                                    duration?.let {
                                        Text(text = " | ${it} Min", modifier = Modifier.padding(horizontal = 4.dp))
                                    }
                                }

                                if (genres.isNotEmpty()) {
                                    Text(text = "Genres", style = MaterialTheme.typography.labelMedium)
                                    LazyHorizontalGrid(
                                        columns = GridCells.Adaptive(minCellWidth = 80.dp),
                                        modifier = Modifier.padding(bottom = 16.dp)
                                    ) {
                                        items(genres) { genre ->
                                            Chip(
                                                label = { Text(text = genre.name) },
                                                modifier = Modifier.focusable(focusRequester = focusRequester)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.padding(bottom = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    studio?.let {
                                        Text(text = "Studio: $it")
                                    }
                                    director?.let {
                                        Text(text = " | Regisseur: $it")
                                    }
                                }

                                overview?.let {
                                    Text(
                                        text = "Übersicht",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }

                                if (cast.isNotEmpty()) {
                                    Text(
                                        text = "Darsteller",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                                    )
                                    Text(
                                        text = cast.joinToString(", ") { it.name },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }

                                Row(
                                    modifier = Modifier.padding(top = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ToggleButton(
                                        checked = isWatchlisted,
                                        onClick = onToggleWatchlist,
                                        modifier = Modifier.focusable(focusRequester = focusRequester)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bookmark,
                                            contentDescription = if (isWatchlisted) "Von Watchlist entfernen" else "Zur Watchlist hinzufügen"
                                        )
                                    }

                                    Text(
                                        text = "Bewertung: ${userRating.toString()}",
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )

                                    Slider(
                                        value = userRating,
                                        onValueChange = onRatingChange,
                                        valueRange = 0f..5f,
                                        steps = 5,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverImage(
    url: String?,
    modifier: Modifier = Modifier
) {
    val painter = rememberAsyncImagePainter(
        model = url ?: "",
        onError = { _ -> },
        onLoading = { _ -> }
    )
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        if (url.isNullOrBlank()) {
            Text(
                text = "Kein Cover",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

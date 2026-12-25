package de.entencenter.mobile.ui.mediathek

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.image.AsyncImage
import androidx.compose.foundation.image.ContentScale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.*
import de.entencenter.core.data.repository.*
import kotlinx.coroutines.launch

@Composable
fun SeriesDetailScreen(
    series: MediaItem,
    onBack: () -> Unit,
    mediaLibraryRepository: MediaLibraryRepository,
    watchlistRepository: WatchlistRepository,
    ratingRepository: RatingRepository,
    continueWatchingRepository: ContinueWatchingRepository
) {
    val scope = rememberCoroutineScope()

    var seasons by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var episodes by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var expandedSeasons by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isWatchlisted by remember { mutableStateOf(false) }
    var userRating by remember { mutableStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(series.id) {
        scope.launch {
            seasons = mediaLibraryRepository.getSeasonsForSeries(series.id)
            if (seasons.isNotEmpty()) {
                val firstSeason = seasons.first()
                expandedSeasons = expandedSeasons + firstSeason.id
                episodes = mediaLibraryRepository.getEpisodesForSeason(firstSeason.id)
            }
            isWatchlisted = watchlistRepository.isWatchlisted(series.id)
            userRating = ratingRepository.getRating(series.id)
            isLoading = false
        }
    }

    val toggleWatchlist = {
        scope.launch {
            if (isWatchlisted) {
                watchlistRepository.removeFromWatchlist(series.id)
            } else {
                watchlistRepository.addToWatchlist(series.id)
            }
            isWatchlisted = !isWatchlisted
        }
    }

    val onRatingChange = { rating: Float ->
        scope.launch {
            ratingRepository.saveRating(series.id, rating)
            userRating = rating
        }
    }

    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = series.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AsyncImage(
                    model = series.coverUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = series.title,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = series.year?.toString() ?: "",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "FSK ${series.fskRating}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = series.genres.joinToString(", "),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Text(
                        text = series.description ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = toggleWatchlist) {
                        Icon(
                            imageVector = if (isWatchlisted) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = if (isWatchlisted) "Von Watchlist entfernen" else "Zur Watchlist hinzufügen"
                        )
                        Text(
                            text = if (isWatchlisted) "Auf Watchlist" else "Watchlist"
                        )
                    }
                    RatingBar(
                        value = userRating,
                        onValueChange = onRatingChange
                    )
                }
            }

            Divider()

            Text(
                text = "Staffeln",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 16.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = seasons,
                    key = { it.id }
                ) { season ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clickable {
                                scope.launch {
                                    val seasonId = season.id
                                    if (expandedSeasons.contains(seasonId)) {
                                        expandedSeasons = expandedSeasons - seasonId
                                    } else {
                                        expandedSeasons = expandedSeasons + seasonId
                                        val loadedEpisodes = mediaLibraryRepository.getEpisodesForSeason(seasonId)
                                        episodes = loadedEpisodes
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = season.title.takeIf { it.isNotEmpty() } ?: "Staffel ${season.seasonNumber}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (expandedSeasons.contains(season.id)) {
                                    Icons.Default.ExpandLess
                                } else {
                                    Icons.Default.ExpandMore
                                },
                                contentDescription = null
                            )
                        }

                        if (expandedSeasons.contains(season.id)) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                items(
                                    items = episodes,
                                    key = { it.id }
                                ) { episode ->
                                    ListItem(
                                        modifier = Modifier.fillMaxWidth(),
                                        headlineText = {
                                            Text(
                                                text = episode.title.takeIf { it.isNotEmpty() } ?: "Episode ${episode.episodeNumber}"
                                            )
                                        },
                                        supportingText = {
                                            Text(text = episode.description ?: "")
                                        },
                                        leading = {
                                            AsyncImage(
                                                model = episode.thumbnailUrl,
                                                contentDescription = null,
                                                modifier = Modifier.size(48.dp),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Divider()
                }
            }
        }
    }
}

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaType
import de.entencenter.core.data.repository.EntenCenterRepository

private enum class LibraryFilter(val label: String) {
    ALL("Alle"),
    MOVIES("Filme"),
    SERIES("Serien"),
    MUSIC("Musik"),
    IMAGES("Bilder"),
    DOCS("Dokumente"),
    WATCHLIST("Watchlist")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repository: EntenCenterRepository,
    onPlay: (PlayerRequest) -> Unit,
    onMessage: (String) -> Unit
) {
    val allItems by repository.mediaItems.collectAsState()
    val profiles by repository.profiles.collectAsState()
    val activeProfileId by repository.activeProfileId.collectAsState()
    val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var selectedItem by remember { mutableStateOf<MediaItem?>(null) }

    val fskAllowed = remember(allItems, activeProfile.fskRating) {
        allItems.filter { (it.parentalControlFsk ?: 0) <= activeProfile.fskRating.ageLimit }
    }

    val continueWatching = remember(fskAllowed) {
        fskAllowed.filter { it.playPositionMs > 0L && !it.isSeen }
    }

    val filteredItems = remember(fskAllowed, selectedFilter, searchQuery) {
        val byCategory = when (selectedFilter) {
            LibraryFilter.ALL -> fskAllowed
            LibraryFilter.MOVIES -> fskAllowed.filter { it.isMovie }
            LibraryFilter.SERIES -> fskAllowed.filter { it.isSeries || it.isEpisode }
            LibraryFilter.MUSIC -> fskAllowed.filter { it.isMusic }
            LibraryFilter.IMAGES -> fskAllowed.filter { it.isImage }
            LibraryFilter.DOCS -> fskAllowed.filter { it.isDocument }
            LibraryFilter.WATCHLIST -> fskAllowed.filter { it.isWatchlisted }
        }
        val query = searchQuery.trim().lowercase()
        if (query.isEmpty()) byCategory
        else byCategory.filter {
            it.title.lowercase().contains(query) ||
                it.overview.orEmpty().lowercase().contains(query) ||
                it.genres.any { g -> g.lowercase().contains(query) }
        }
    }

    val heroItem = fskAllowed.firstOrNull { it.externalUrl != null } ?: fskAllowed.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "EntenCenter+",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Profil: ${activeProfile.name} · FSK ${activeProfile.fskRating.ageLimit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "NAS Online",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
                placeholder = { Text("Filme, Serien, Musik suchen…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Suchen") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Suche leeren")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (heroItem != null && searchQuery.isBlank() && selectedFilter == LibraryFilter.ALL) {
            item {
                HeroBannerCard(
                    item = heroItem,
                    onPlay = {
                        onPlay(
                            PlayerRequest(
                                title = heroItem.displayTitle,
                                subtitle = heroItem.genres.joinToString(" · ").ifEmpty { "NAS-Mediathek" },
                                streamUrl = heroItem.externalUrl
                            )
                        )
                    },
                    onDetails = { selectedItem = heroItem }
                )
            }
        }

        if (continueWatching.isNotEmpty() && searchQuery.isBlank()) {
            item {
                Text(
                    text = "Weiterschauen",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(continueWatching, key = { "cw_${it.id}" }) { item ->
                        ContinueWatchingCard(
                            item = item,
                            onClick = {
                                onPlay(
                                    PlayerRequest(
                                        title = item.displayTitle,
                                        subtitle = "Fortsetzen ab ${item.playPositionMs / 60_000L} Min",
                                        streamUrl = item.externalUrl
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LibraryFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        item {
            Text(
                text = if (selectedFilter == LibraryFilter.ALL) "Mediathek (${filteredItems.size})"
                else "${selectedFilter.label} (${filteredItems.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (filteredItems.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Keine Inhalte gefunden", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Passen Sie den Filter, die Suche oder die FSK-Freigabe des Profils an.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                MediaRowCard(
                    item = item,
                    onClick = { selectedItem = item },
                    onToggleWatchlist = {
                        repository.toggleWatchlist(item.id)
                        onMessage(
                            if (!item.isWatchlisted) "Zur Watchlist hinzugefügt"
                            else "Von Watchlist entfernt"
                        )
                    },
                    onPlay = {
                        onPlay(
                            PlayerRequest(
                                title = item.displayTitle,
                                subtitle = item.resolution ?: item.codec ?: "Mediathek",
                                streamUrl = item.externalUrl
                            )
                        )
                    }
                )
            }
        }
    }

    val detail = selectedItem?.let { current -> allItems.firstOrNull { it.id == current.id } ?: current }
    if (detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedItem = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(detail.displayTitle, style = MaterialTheme.typography.headlineSmall)
                Text(
                    listOfNotNull(
                        detail.year?.toString(),
                        detail.durationMinutes?.takeIf { it > 0 }?.let { "$it Min" },
                        detail.resolution,
                        detail.parentalControlFsk?.let { "FSK $it" }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!detail.overview.isNullOrBlank()) {
                    Text(detail.overview.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            selectedItem = null
                            onPlay(
                                PlayerRequest(
                                    title = detail.displayTitle,
                                    subtitle = detail.genres.joinToString(" · ").ifEmpty { "NAS" },
                                    streamUrl = detail.externalUrl
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("detail_play_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abspielen")
                    }
                    OutlinedButton(onClick = { repository.toggleWatchlist(detail.id) }) {
                        Icon(
                            if (detail.isWatchlisted) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Watchlist"
                        )
                    }
                    OutlinedButton(onClick = { repository.toggleFavorite(detail.id) }) {
                        Icon(
                            if (detail.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorit"
                        )
                    }
                    OutlinedButton(onClick = { repository.toggleSeen(detail.id) }) {
                        Icon(
                            if (detail.isSeen) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = "Gesehen"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    item: MediaItem,
    onPlay: () -> Unit,
    onDetails: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF78350F))
                )
            )
            .clickable(onClick = onDetails)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Empfohlen vom NAS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                text = item.displayTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Text(
                text = item.overview.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier.testTag("hero_play_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jetzt ansehen")
                }
                OutlinedButton(onClick = onDetails) {
                    Text("Details", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(210.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = mediaIcon(item.type),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LinearProgressIndicator(
                progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Text(
                text = "${item.progressPercent.toInt()}% angesehen · ${item.formattedDuration}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MediaRowCard(
    item: MediaItem,
    onClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onPlay: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = mediaIcon(item.type),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    item.year?.toString(),
                    item.genres.firstOrNull(),
                    item.resolution
                ).joinToString(" · ")
                Text(
                    text = meta.ifEmpty { item.status.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (item.rating != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = String.format("%.1f", item.rating),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            IconButton(onClick = onToggleWatchlist) {
                Icon(
                    imageVector = if (item.isWatchlisted) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Watchlist umschalten",
                    tint = if (item.isWatchlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Abspielen",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun mediaIcon(type: MediaType): ImageVector = when (type) {
    MediaType.MOVIE -> Icons.Default.Movie
    MediaType.SERIES, MediaType.EPISODE -> Icons.Default.Tv
    MediaType.MUSIC, MediaType.ALBUM, MediaType.TRACK -> Icons.Default.MusicNote
    MediaType.IMAGE -> Icons.Default.Image
    MediaType.DOCUMENT -> Icons.Default.Description
    MediaType.OTHER -> Icons.Default.Movie
}

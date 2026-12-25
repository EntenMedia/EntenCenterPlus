package de.entencenter.mobile.ui.mediathek

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.LocalNavController
import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.Genre
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.repository.MediaLibraryRepository
import de.entencenter.core.data.repository.MediaLibraryRepositoryImpl
import kotlinx.coroutines.launch

enum class SortBy {
    NAME, DATE, SIZE, RATING
}

@Composable
fun MediaLibraryScreen(
    modifier: Modifier = Modifier,
    repository: MediaLibraryRepository = MediaLibraryRepositoryImpl()
) {
    val navController = LocalNavController.current
    var category by remember { mutableStateOf(MediaCategory.FILME) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf<Genre?>(null) }
    var selectedLetter by remember { mutableStateOf<String?>(null) }
    var sortBy by remember { mutableStateOf(SortBy.NAME) }
    var filtersExpanded by remember { mutableStateOf(false) }

    val criteria = remember(category, searchQuery, selectedGenre, selectedLetter, sortBy) {
        FilterCriteria(
            category = category,
            query = searchQuery,
            genre = selectedGenre,
            letter = selectedLetter,
            sortBy = sortBy
        )
    }

    val items by remember { mutableStateOf(emptyList<MediaItem>()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(criteria) {
        scope.launch {
            val loaded = repository.getMediaItems(criteria)
            items = loaded
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(text = "Mediathek") },
            actions = {
                IconButton(onClick = {}) {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Suche")
                }
            }
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text(text = "Suche") },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )

        TabRow(
            selectedTabIndex = category.ordinal,
            modifier = Modifier.fillMaxWidth()
        ) {
            MediaCategory.entries.forEach { cat ->
                Tab(
                    text = { Text(text = cat.name) },
                    selected = cat == category,
                    onClick = { category = cat }
                )
            }
        }

        AnimatedVisibility(
            visible = filtersExpanded,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Filter", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Genre.entries.forEach { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { selectedGenre = if (selectedGenre == genre) null else genre },
                            label = { Text(text = genre.name) }
                        )
                    }
                    ('A'..'Z').forEach { letter ->
                        val l = letter.toString()
                        FilterChip(
                            selected = selectedLetter == l,
                            onClick = { selectedLetter = if (selectedLetter == l) null else l },
                            label = { Text(text = l) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Sortieren nach", style = MaterialTheme.typography.bodyMedium)
                    SegmentedButton(
                        selected = sortBy,
                        onClick = { sortBy = it }
                    ) {
                        SortBy.entries.forEach { s ->
                            SegmentedButtonButton(
                                onClick = { sortBy = s },
                                label = { Text(text = s.name) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { filtersExpanded = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Filter ausblenden")
                }
            }
        }

        Button(
            onClick = { filtersExpanded = true },
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(text = "Filter einblenden")
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minColumnWidth = 160.dp),
            modifier = Modifier.weight(1f).padding(16.dp)
        ) {
            items(items, key = { it.id }) { item ->
                MediaLibraryItem(
                    item = item,
                    onClick = { navController.navigate("mediathek/detail/${item.id}") }
                )
            }
        }
    }
}

@Composable
private fun MediaLibraryItem(item: MediaItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .width(160.dp)
            .height(240.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clip(RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when (item.category) {
                    MediaCategory.FILME -> Icons.Default.Movie
                    MediaCategory.SERIEN -> Icons.Default.Television
                    MediaCategory.MUSIK -> Icons.Default.MusicNote
                    MediaCategory.BILDER -> Icons.Default.Image
                    MediaCategory.DOKUMENTE -> Icons.Default.Description
                    else -> Icons.Default.Media
                },
                contentDescription = null,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = item.subtitle ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

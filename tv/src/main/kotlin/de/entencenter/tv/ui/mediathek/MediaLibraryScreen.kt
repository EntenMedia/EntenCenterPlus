package de.entencenter.tv.ui.mediathek

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.focusRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.HorizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.image.AsyncImage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LocalLifecycleOwner
import androidx.lifecycle.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.LocalNavController
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.Checkbox
import androidx.tv.material3.CircularProgressIndicator
import androidx.tv.material3.Icon
import androidx.tv.material3.Icons
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.Tab
import androidx.tv.material3.TabRow
import androidx.tv.material3.Text
import androidx.tv.material3.TextField
import androidx.tv.material3.TopAppBar
import androidx.tv.material3.TopAppBarDefaults
import androidx.tv.material3.TvScaffold
import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.model.Genre
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.repository.MediaLibraryRepository
import kotlinx.coroutines.launch

@Composable
fun MediaLibraryScreen(
    repository: MediaLibraryRepository,
    navController: NavController = LocalNavController.current,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(MediaCategory.FILME) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGenreIds by remember { mutableStateOf(emptySet<String>()) }
    var selectedFsk by remember { mutableStateOf<FskRating?>(null) }
    var selectedLetter by remember { mutableStateOf<String?>(null) }
    var sortBy by remember { mutableStateOf("Titel") }

    val scope = rememberCoroutineScope()
    val firstItemFocus = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val criteria by remember {
        derivedStateOf {
            FilterCriteria(
                category = selectedCategory,
                query = searchQuery,
                genreIds = selectedGenreIds,
                fskRating = selectedFsk,
                letter = selectedLetter,
                sortBy = sortBy
            )
        }
    }

    val mediaItems by repository.getMediaItems(criteria).collectAsStateWithLifecycle(
        initialValue = emptyList(),
        lifecycleOwner = lifecycleOwner
    )
    val genres by repository.getGenres(selectedCategory).collectAsStateWithLifecycle(
        initialValue = emptyList(),
        lifecycleOwner = lifecycleOwner
    )

    LaunchedEffect(Unit) {
        scope.launch {
            delay(150)
            firstItemFocus.requestFocus()
        }
    }

    TvScaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Mediathek") },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(text = "Suche") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            CategoryTabRow(
                selected = selectedCategory,
                onCategorySelected = { selectedCategory = it },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            )

            FilterRow(
                genres = genres,
                selectedGenreIds = selectedGenreIds,
                onGenreToggled = { selectedGenreIds = it },
                selectedFsk = selectedFsk,
                onFskSelected = { selectedFsk = it },
                selectedLetter = selectedLetter,
                onLetterSelected = { selectedLetter = it },
                sortBy = sortBy,
                onSortChanged = { sortBy = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (mediaItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Keine Medien gefunden")
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(
                        items = mediaItems,
                        key = { it.id }
                    ) { item ->
                        val isFirst = item == mediaItems.firstOrNull()
                        MediaCard(
                            item = item,
                            onClick = { navController.navigate("media_detail/${item.id}") },
                            modifier = Modifier
                                .focusable()
                                .focusRequester(if (isFirst) firstItemFocus else FocusRequester())
                                .clickable(onClick = { navController.navigate("media_detail/${item.id}") })
                                .aspectRatio(2f / 3f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTabRow(
    selected: MediaCategory,
    onCategorySelected: (MediaCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    TabRow(
        selectedTabIndex = selected.ordinal,
        modifier = modifier
    ) {
        MediaCategory.values().forEachIndexed { index, category ->
            Tab(
                selected = index == selectedTabIndex,
                onClick = { onCategorySelected(category) },
                text = { Text(text = category.entryName) }
            )
        }
    }
}

@Composable
private fun FilterRow(
    genres: List<Genre>,
    selectedGenreIds: Set<String>,
    onGenreToggled: (Set<String>) -> Unit,
    selectedFsk: FskRating?,
    onFskSelected: (FskRating?) -> Unit,
    selectedLetter: String?,
    onLetterSelected: (String?) -> Unit,
    sortBy: String,
    onSortChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    HorizontalScroll(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Genre:",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(end = 8.dp)
            )
            genres.forEach { genre ->
                val selected = genre.id in selectedGenreIds
                Checkbox(
                    checked = selected,
                    onCheckedChange = { checked ->
                        onGenreToggled(
                            if (checked) selectedGenreIds + genre.id else selectedGenreIds - genre.id
                        )
                    },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = genre.name,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            Text(
                text = "FSK:",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 16.dp, end = 8.dp)
            )
            FskRating.values().forEach { fsk ->
                val selected = selectedFsk == fsk
                RadioButton(
                    selected = selected,
                    onClick = { onFskSelected(if (selected) null else fsk) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = fsk.entryName,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            Text(
                text = "Buchstabe:",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 16.dp, end = 8.dp)
            )
            ('A'..'Z').forEach { letter ->
                val label = letter.toString()
                val selected = selectedLetter == label
                Button(
                    onClick = { onLetterSelected(if (selected) null else label) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(text = label)
                }
            }
            Button(
                onClick = { onLetterSelected(null) },
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Text(text = "#")
            }

            Text(
                text = "Sortieren:",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 16.dp, end = 8.dp)
            )
            listOf("Titel", "Jahr", "Bewertung", "Datum").forEach { sortLabel ->
                val selected = sortBy == sortLabel
                Button(
                    onClick = { onSortChanged(sortLabel) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(text = sortLabel)
                }
            }
        }
    }
}

@Composable
private fun MediaCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item.coverUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier
                        .size(120.dp)
                        .aspectRatio(2f / 3f),
                    contentScale = ContentScale.Crop
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                textOverflow = TextOverflow.Ellipsis,
                maxLines = 2,
                modifier = Modifier.padding(top = 8.dp, horizontal = 4.dp)
            )
        }
    }
}

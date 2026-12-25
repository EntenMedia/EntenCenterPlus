package de.entencenter.mobile.ui.mediathek

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.rememberScrollState
import androidx.compose.foundation.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.Genre
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.mobile.theme.MobileTheme
import de.entencenter.mobile.ui.mediathek.component.GenreChip
import de.entencenter.mobile.ui.mediathek.component.MediaItemCard
import de.entencenter.mobile.ui.mediathek.component.SortMenu
import de.entencenter.mobile.ui.mediathek.viewmodel.SearchUiState
import de.entencenter.mobile.ui.mediathek.viewmodel.SearchViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onMediaItemClick: (MediaItem) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf(uiState.query) }
    var showSortMenu by remember { mutableStateOf(false) }

    val widthDp = with(LocalConfiguration.current) { screenWidthDp }
    val isTablet = widthDp >= 600

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(text = "Suche") },
            actions = {
                IconButton(
                    onClick = { showSortMenu = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Sortieren und filtern"
                    )
                }
            },
            colors = TopAppBarDefaults.mediumTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        )

        TextField(
            value = query,
            onValueChange = { newQuery ->
                query = newQuery
                viewModel.search(newQuery)
            },
            label = { Text(text = "Medien, Titel, Personen suchen") },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = ""; viewModel.search("") }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Löschen")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (uiState.categories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.filterCriteria.category == null,
                    onClick = { viewModel.setFilter(uiState.filterCriteria.copy(category = null)) },
                    label = { Text(text = "Alle Kategorien") }
                )
                uiState.categories.forEach { category ->
                    FilterChip(
                        selected = uiState.filterCriteria.category == category.id,
                        onClick = { viewModel.setFilter(uiState.filterCriteria.copy(category = category.id)) },
                        label = { Text(text = category.name) }
                    )
                }
            }
        }

        if (uiState.genres.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Genres",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = 8.dp)
                )
                uiState.genres.forEach { genre ->
                    val isSelected = uiState.filterCriteria.genreIds.contains(genre.id)
                    GenreChip(
                        genre = genre,
                        selected = isSelected,
                        onClick = {
                            val updated = if (isSelected) {
                                uiState.filterCriteria.genreIds.filter { it != genre.id }
                            } else {
                                uiState.filterCriteria.genreIds + genre.id
                            }
                            viewModel.setFilter(uiState.filterCriteria.copy(genreIds = updated))
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showSortMenu,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SortMenu(
                currentCriteria = uiState.filterCriteria,
                onCriteriaChange = { criteria ->
                    viewModel.setFilter(criteria)
                    showSortMenu = false
                },
                onDismiss = { showSortMenu = false }
            )
        }

        val contentModifier = Modifier
            .weight(1f)
            .padding(16.dp)

        when {
            uiState.isLoading && uiState.results.isEmpty() -> {
                Box(modifier = contentModifier.fillMaxSize()) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
            uiState.results.isEmpty() && uiState.query.isNotBlank() -> {
                EmptySearchState(
                    text = "Keine Ergebnisse für „$query“",
                    icon = Icons.Default.SearchOff
                )
            }
            uiState.results.isEmpty() -> {
                EmptySearchState(
                    text = "Gib einen Suchbegriff ein, um Medien zu finden",
                    icon = Icons.Default.Search
                )
            }
            else -> {
                if (isTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = contentModifier
                    ) {
                        gridItems(items = uiState.results, key = { it.id }) { item ->
                            MediaItemCard(
                                item = item,
                                onClick = { onMediaItemClick(item) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = contentModifier
                    ) {
                        lazyItems(items = uiState.results, key = { it.id }) { item ->
                            MediaItemCard(
                                item = item,
                                onClick = { onMediaItemClick(item) }
                            )
                        }
                    }
                }
            }
        }

        uiState.error?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Composable
private fun EmptySearchState(text: String, icon: ImageVector) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

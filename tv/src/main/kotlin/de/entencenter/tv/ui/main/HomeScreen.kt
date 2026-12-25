package de.entencenter.tv.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.DirectionalFocus
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.UserProfile

data class CachedMediaItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val posterUrl: String? = null,
    val category: String = "",
    val fskRating: Int = 0,
    val durationMs: Long = 0,
    val playPositionMs: Long = 0
)

data class MediaItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val posterUrl: String? = null,
    val category: String = ""
)

@Composable
fun HomeScreen(
    continueWatching: List<CachedMediaItem> = emptyList(),
    watchlist: List<CachedMediaItem> = emptyList(),
    categories: List<MediaCategory> = emptyList(),
    onCategorySelected: (MediaCategory) -> Unit = {},
    onMediaItemSelected: (CachedMediaItem) -> Unit = {},
    onSearchClicked: () -> Unit = {},
    onProfileClicked: (UserProfile?) -> Unit = {}
) {
    val selectedCategory by remember { mutableStateOf<MediaCategory?>(null) }
    val firstFocusRequester = remember { FocusRequester() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "entencenter",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                actions = {
                    IconButton(onClick = onSearchClicked) {
                        Icon(
                            imageVector = androidx.compose.material3.Icons.Default.Search,
                            contentDescription = "Suchen"
                        )
                    }
                    IconButton(onClick = { onProfileClicked(null) }) {
                        Icon(
                            imageVector = androidx.compose.material3.Icons.Default.AccountCircle,
                            contentDescription = "Benutzerprofil"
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
                .focusable(focusRequester = firstFocusRequester)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mediathek",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
            }

            if (categories.isNotEmpty()) {
                SectionHeader(text = "Kategorien")
                LazyRow(
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(categories, key = { it.toString() }) { category ->
                        CategoryChip(
                            category = category,
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = category
                                onCategorySelected(category)
                            }
                        )
                    }
                }
            }

            if (continueWatching.isNotEmpty()) {
                SectionHeader(text = "Weiter schauen")
                MediaRow(
                    items = continueWatching,
                    onItemClick = onMediaItemSelected
                )
            }

            if (watchlist.isNotEmpty()) {
                SectionHeader(text = "Watchlist")
                MediaRow(
                    items = watchlist,
                    onItemClick = onMediaItemSelected
                )
            }

            SectionHeader(text = "Empfohlene Inhalte")
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(count = 20, key = { it.toString() }) { index ->
                    MediaCard(
                        title = "Inhalt $index",
                        subtitle = "Genre • FSK 12",
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp)
    )
}

@Composable
fun CategoryChip(
    category: MediaCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .focusable()
            .focusProperties {
                directionalFocus = DirectionalFocus.None
            }
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = category.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun MediaRow(
    items: List<CachedMediaItem>,
    onItemClick: (CachedMediaItem) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().height(260.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = { it.id }) { item ->
            MediaCard(
                title = item.title,
                subtitle = item.subtitle,
                onClick = { onItemClick(item) }
            )
        }
    }
}

@Composable
fun MediaCard(
    title: String,
    subtitle: String = "",
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .focusable()
            .focusProperties {
                directionalFocus = DirectionalFocus.None
            }
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(180.dp)
                    .background(Color(0xFF333333)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = androidx.compose.material3.Icons.Default.PlayCircle,
                    contentDescription = null,
                    tint = Color.White
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp)
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

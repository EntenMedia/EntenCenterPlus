package de.entencenter.tv.ui.mediathek

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusTarget
import androidx.compose.foundation.image.AsyncImage
import androidx.compose.foundation.image.ContentScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Overflow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.collectAsStateWithLifecycle
import coil3.compose.ImageLoader
import coil3.compose.LocalImageLoader
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.repository.MediaLibraryRepository

@Composable
fun ImageGalleryScreen(
    nasId: String,
    folderPath: String? = null,
    onImageClick: (MediaItem) -> Unit = {},
    repository: MediaLibraryRepository
) {
    val context = LocalContext.current
    val imageLoader = remember {
        ImageLoader.Builder(context)
            .build()
    }

    val items: List<MediaItem> by repository.getMediaItems(MediaCategory.IMAGES, nasId, folderPath)
        .collectAsStateWithLifecycle(initial = emptyList())

    var selectedItem by remember { mutableStateOf<MediaItem?>(null) }
    var showDetail by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalImageLoader, imageLoader) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = "Bilder", color = Color.White) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
                )
            },
            backgroundColor = Color.Black,
            contentColor = Color.White
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(Color.Black)
            ) {
                if (items.isEmpty()) {
                    Text(
                        text = "Keine Bilder gefunden",
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxSize()
                            .align(Alignment.Center)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(items, key = { it.id.toString() }) { mediaItem ->
                            val imageUrl = mediaItem.thumbnailUrl?.takeIf { it.isNotEmpty() } ?: mediaItem.url
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .clip(RoundedShape(8.dp))
                                    .focusable()
                                    .focusTarget()
                                    .onKeyEvent {
                                        if (it.key == Key.DPAD_CENTER || it.key == Key.ENTER) {
                                            onImageClick(mediaItem)
                                            selectedItem = mediaItem
                                            showDetail = true
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .clickable {
                                        onImageClick(mediaItem)
                                        selectedItem = mediaItem
                                        showDetail = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = imageUrl,
                                    contentDescription = mediaItem.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Text(
                                    text = mediaItem.title,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(4.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = Overflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showDetail,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .focusable()
                            .focusTarget()
                            .onKeyEvent {
                                if (it.key == Key.BACK || it.key == Key.ESCAPE) {
                                    showDetail = false
                                    true
                                } else if (selectedItem != null) {
                                    val currentIndex = items.indexOfFirst { it.id == selectedItem?.id }
                                    if (currentIndex != -1) {
                                        when (it.key) {
                                            Key.DPAD_LEFT -> {
                                                val newIndex = (currentIndex - 1 + items.size) % items.size
                                                selectedItem = items[newIndex]
                                                true
                                            }
                                            Key.DPAD_RIGHT -> {
                                                val newIndex = (currentIndex + 1) % items.size
                                                selectedItem = items[newIndex]
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                } else {
                                    false
                                }
                            }
                    ) {
                        selectedItem?.let { item ->
                            val imageUrl = item.url
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            Button(
                                onClick = { showDetail = false },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0x7F000000)
                                )
                            ) {
                                Text(text = "Schließen", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

package de.entencenter.tv.ui.preview.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.AspectRatio
import androidx.compose.foundation.layout.ContentScale
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import androidx.tv.material.FocusIndicator
import androidx.tv.material.Surface
import androidx.tv.material.Text
import de.entencenter.core.data.model.ImageItem

@Composable
fun GalleryGrid(
    items: List<ImageItem>,
    columns: Int = 3,
    itemAspectRatio: Float = 3f / 4f,
    onImageClick: (ImageItem) -> Unit,
    onImageFocusChanged: ((ImageItem, Boolean) -> Unit) = { _, _ -> },
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    thumbnailPainter: ((ImageItem) -> Painter)? = null
) {
    LazyVerticalGrid(
        modifier = modifier,
        columns = GridCells.Fixed(columns),
        contentPadding = contentPadding,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) {
        items(
            items = items,
            key = { it.id }
        ) { imageItem ->
            ImageGridItem(
                item = imageItem,
                itemAspectRatio = itemAspectRatio,
                onClick = { onImageClick(imageItem) },
                onFocusChanged = { focused -> onImageFocusChanged(imageItem, focused) },
                thumbnailPainter = thumbnailPainter
            )
        }
    }
}

@Composable
private fun ImageGridItem(
    item: ImageItem,
    itemAspectRatio: Float,
    onClick: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    thumbnailPainter: ((ImageItem) -> Painter)?,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    val itemModifier = modifier
        .focusRequester(focusRequester)
        .focusable()
        .focusProperties {
            onFocusChanged = { focused ->
                isFocused = focused
                onFocusChanged(focused)
            }
        }
        .clickable(onClick = onClick)
        .fillMaxWidth()
        .aspectRatio(itemAspectRatio)

    Box(
        modifier = itemModifier,
        contentAlignment = Alignment.Center
    ) {
        FocusIndicator(
            focused = isFocused,
            modifier = Modifier.fillMaxSize()
        )

        thumbnailPainter?.let { painter ->
            Image(
                painter = painter(item),
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } ?: run {
            Surface(
                color = Color(0xFF3B3B3B),
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = item.name,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

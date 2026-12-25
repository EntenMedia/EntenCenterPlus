package de.entencenter.mobile.ui.player.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.GridCells
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowSizeClass
import androidx.compose.ui.window.WindowWidthSizeClass

@Composable
fun <T> AdaptivePlayerLayout(
    modifier: Modifier = Modifier,
    windowSizeClass: WindowSizeClass,
    items: List<T>,
    itemContent: @Composable (T) -> Unit
) {
    val isTablet = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    if (isTablet) {
        LazyVerticalGrid(
            modifier = modifier,
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items) { item ->
                itemContent(item)
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
        ) {
            items(items) { item ->
                itemContent(item)
            }
        }
    }
}

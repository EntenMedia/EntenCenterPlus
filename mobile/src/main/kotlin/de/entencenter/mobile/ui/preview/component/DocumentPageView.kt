package de.entencenter.mobile.ui.preview.component

import android.graphics.Bitmap
import androidx.compose.foundation.image.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.pager.HorizontalPager
import androidx.compose.foundation.lazy.pager.horizontalPager
import androidx.compose.foundation.lazy.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import de.entencenter.core.data.model.DocumentPage

@Composable
fun DocumentPageView(
    pages: List<DocumentPage>,
    initialPage: Int = 0,
    onPageChange: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (pages.isEmpty()) {
        EmptyDocumentState(modifier = modifier)
        return
    }

    val safeInitialPage = initialPage.coerceIn(0, pages.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitialPage)
    val coroutineScope = rememberCoroutineScope()

    HorizontalPager(
        state = pagerState,
        pageCount = pages.size,
        modifier = modifier
    ) { pageIndex ->
        val page = pages[pageIndex]
        DocumentPageContent(
            page = page,
            pageIndex = pageIndex,
            totalPages = pages.size,
            onPageChange = { targetPage ->
                coroutineScope.launch {
                    pagerState.animateScrollToPage(targetPage)
                }
            }
        )
    }
}

@Composable
private fun DocumentPageContent(
    page: DocumentPage,
    pageIndex: Int,
    totalPages: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {},
        verticalAlignment = Alignment.CenterHorizontally,
        horizontalAlignment = Alignment.CenterVertically
    ) {
        if (page.isLoading) {
            LoadingIndicator()
        } else if (page.error != null) {
            ErrorState(
                error = page.error ?: "",
                onRetry = { onPageChange(pageIndex) }
            )
        } else {
            val imageBitmap = page.bitmap?.toImageBitmap()
            if (imageBitmap != null) {
                DocumentImage(
                    imageBitmap = imageBitmap,
                    pageNumber = page.pageNumber,
                    totalPages = totalPages
                )
            } else {
                PlaceholderState(pageNumber = page.pageNumber)
            }
        }

        PageIndicator(
            currentPage = pageIndex + 1,
            totalPages = totalPages,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }
}

@Composable
private fun DocumentImage(
    imageBitmap: ImageBitmap,
    pageNumber: Int,
    totalPages: Int,
    modifier: Modifier = Modifier
) {
    Image(
        bitmap = imageBitmap,
        contentDescription = "Seite $pageNumber von $totalPages",
        modifier = modifier
            .fillMaxSize()
            .wrapContentSize(Alignment.Center),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun LoadingIndicator(modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier.align(Alignment.Center),
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ErrorState(
    error: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .fillMaxSize()
            .wrapContentSize(Alignment.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Fehler beim Laden der Seite",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = error,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text(text = "Wiederholen")
        }
    }
}

@Composable
private fun PlaceholderState(pageNumber: Int, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier.fillMaxSize().wrapContentSize(Alignment.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Seite $pageNumber",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Vorschau nicht verfügbar",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PageIndicator(
    currentPage: Int,
    totalPages: Int,
    modifier: Modifier = Modifier
) {
    Text(
        text = "$currentPage / $totalPages",
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun EmptyDocumentState(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = "Keine Seiten verfügbar",
            modifier = Modifier.align(Alignment.Center),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

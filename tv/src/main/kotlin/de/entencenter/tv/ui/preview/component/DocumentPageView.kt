package de.entencenter.tv.ui.preview.component

import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.scale
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import de.entencenter.core.data.model.DocumentPage
import de.entencenter.tv.ui.player.component.OverscanSafeContainer

@Composable
fun DocumentPageView(
    page: DocumentPage,
    imageBitmap: ImageBitmap? = null,
    onPageChange: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 200)
    )

    val canGoPrevious = page.pageNumber > 1

    OverscanSafeContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(page.width.toFloat() / page.height.coerceAtLeast(1).toFloat())
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(scale),
                        contentDescription = "Dokumentseite ${page.pageNumber}"
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Seite ${page.pageNumber} ist nicht verfügbar",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { onPageChange?.invoke(page.pageNumber - 1) },
                    enabled = canGoPrevious && onPageChange != null,
                    modifier = Modifier.padding(start = 32.dp)
                ) {
                    Text(text = "Vorherige Seite")
                }

                Text(
                    text = "Seite ${page.pageNumber}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )

                Button(
                    onClick = { onPageChange?.invoke(page.pageNumber + 1) },
                    enabled = onPageChange != null,
                    modifier = Modifier.padding(end = 32.dp)
                ) {
                    Text(text = "Nächste Seite")
                }
            }
        }
    }
}

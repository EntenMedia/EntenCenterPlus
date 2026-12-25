package de.entencenter.tv.ui.mediathek.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.focusRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Overflow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.maxLines
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.image.AsyncImage
import androidx.compose.material3.MaterialTheme
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.model.MediaItem

@Composable
fun MediaItemCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showFsk: Boolean = true,
    showStatus: Boolean = true
) {
    val focusRequester = FocusRequester()
    Card(
        modifier = modifier
            .focusRequester(focusRequester)
            .clickable(
                enabled = true,
                onClick = onClick,
                role = androidx.compose.foundation.clickable.Role.Button
            ),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val posterUrl = item.posterUrl
            if (posterUrl != null) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .weight(1f)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(4.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFF2A2A2A))
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = Overflow.Ellipsis,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.align(Alignment.Start),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showFsk && item.fskRating != null) {
                    FskBadge(rating = item.fskRating)
                }
                if (showStatus) {
                    StatusBadge(item = item)
                }
            }
        }
    }
}

@Composable
private fun FskBadge(rating: FskRating) {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .background(
                color = Color(0xFF333333),
                shape = RoundedCornerShape(4.dp)
            )
    ) {
        Text(
            text = "FSK ${rating.value}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun StatusBadge(item: MediaItem) {
    val status = if (item.isWatched) {
        "Gesehen"
    } else if (item.isInWatchlist) {
        "Merkliste"
    } else {
        null
    }
    if (status == null) return

    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .background(
                color = Color(0xFF0066CC),
                shape = RoundedCornerShape(4.dp)
            )
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

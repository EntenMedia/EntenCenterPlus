package de.entencenter.tv.ui.mediathek.component

import androidx.compose.foundation.background.background
import androidx.compose.foundation.clickable.clickable
import androidx.compose.foundation.focus.onFocusChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val StarIcon = ImageVector.Builder(
    name = "StarIcon",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path {
        moveTo(12f, 1.7f)
        lineTo(13.5f, 7.6f)
        lineTo(19.8f, 8.9f)
        lineTo(15.2f, 13.2f)
        lineTo(16.5f, 19.4f)
        lineTo(12f, 15.8f)
        lineTo(7.5f, 19.4f)
        lineTo(8.8f, 13.2f)
        lineTo(4.2f, 8.9f)
        lineTo(10.5f, 7.6f)
        lineTo(12f, 1.7f)
        close()
    }
}.build()

@Composable
fun RatingStars(
    rating: Float,
    onRatingChange: ((Float) -> Unit)? = null,
    enabled: Boolean = true,
    starSize: Dp = 32.dp,
    starSpacing: Dp = 6.dp,
    filledColor: Color = MaterialTheme.colorScheme.primary,
    emptyColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(starSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { index ->
            val starValue = index.toFloat() + 1f
            val fill = (rating - index).coerceIn(0f, 1f)
            val isInteractive = enabled && onRatingChange != null
            val isFocused = remember { mutableStateOf(false) }
            val focusRequester = remember { FocusRequester() }

            Box(
                modifier = Modifier
                    .size(starSize)
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        isFocused.value = focusState.isFocused
                    }
                    .clip(CircleShape)
                    .background(
                        if (isFocused.value && isInteractive) filledColor.copy(alpha = 0.12f)
                        else Color.Transparent
                    )
                    .clickable(
                        enabled = isInteractive,
                        onClick = { onRatingChange?.invoke(starValue) },
                        role = Role.Button
                    )
                    .semantics {
                        contentDescription = "Sternebewertung $starValue von 5"
                    }
            ) {
                StarFill(
                    fill = fill,
                    color = filledColor,
                    emptyColor = emptyColor,
                    alpha = if (enabled) 1f else 0.4f,
                    size = starSize
                )
            }
        }
    }
}

@Composable
private fun StarFill(
    fill: Float,
    color: Color,
    emptyColor: Color,
    alpha: Float,
    size: Dp
) {
    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx() }

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = StarIcon,
            contentDescription = null,
            tint = emptyColor.copy(alpha = alpha),
            modifier = Modifier.size(size)
        )
        Box(
            modifier = Modifier
                .width(with(density) { (sizePx * fill).toDp() })
                .height(size)
                .align(Alignment.CenterStart)
                .clipToBounds()
        ) {
            Icon(
                imageVector = StarIcon,
                contentDescription = null,
                tint = color.copy(alpha = alpha),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

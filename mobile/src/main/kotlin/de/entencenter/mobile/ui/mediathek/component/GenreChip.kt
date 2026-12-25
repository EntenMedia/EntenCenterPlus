package de.entencenter.mobile.ui.mediathek.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.Genre

@Composable
fun GenreChip(
    genre: Genre,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val contentColor = LocalContentColor.current
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        selectedContainerColor = MaterialTheme.colorScheme.primary
    )

    FilterChip(
        onClick = { onClick?.invoke() },
        selected = isSelected,
        enabled = onClick != null,
        colors = chipColors,
        modifier = modifier
            .wrapContentSize(),
        label = {
            Text(
                text = genre.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else contentColor
            )
        },
        trailingIcon = {
            if (onRemove != null) {
                Text(
                    text = "×",
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(24.dp, 24.dp)
                        .clickable { onRemove.invoke() }
                )
            }
        }
    )
}

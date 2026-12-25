package de.entencenter.tv.ui.livetv

import androidx.compose.foundation.border
import androidx.compose.foundation.focus.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.livetv.model.Channel

@Composable
fun ChannelReorderMode(
    channels: List<Channel>,
    onReordered: (List<Channel>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedChannels = remember(channels) { mutableStateListOf<Channel>().apply { addAll(channels) } }
    var selectedIndex by remember { mutableStateOf(0) }
    var isReordering by remember { mutableStateOf(false) }

    LaunchedEffect(orderedChannels.size) {
        selectedIndex = selectedIndex.coerceIn(0, orderedChannels.size - 1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DpadCenter, Key.Enter -> {
                            if (!isReordering) {
                                isReordering = true
                            } else {
                                isReordering = false
                                onReordered(orderedChannels.toList())
                            }
                            true
                        }
                        Key.DpadUp -> {
                            if (isReordering && selectedIndex > 0) {
                                val channel = orderedChannels.removeAt(selectedIndex)
                                selectedIndex = selectedIndex - 1
                                orderedChannels.add(selectedIndex, channel)
                            } else if (!isReordering && selectedIndex > 0) {
                                selectedIndex = selectedIndex - 1
                            }
                            true
                        }
                        Key.DpadDown -> {
                            val lastIndex = orderedChannels.size - 1
                            if (isReordering && selectedIndex < lastIndex) {
                                val channel = orderedChannels.removeAt(selectedIndex)
                                selectedIndex = selectedIndex + 1
                                orderedChannels.add(selectedIndex, channel)
                            } else if (!isReordering && selectedIndex < lastIndex) {
                                selectedIndex = selectedIndex + 1
                            }
                            true
                        }
                        Key.Back -> {
                            onDismiss()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        Text(
            text = if (isReordering) "Sender verschieben – OK zum Ablegen" else "Sender auswählen – OK zum Verschieben",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(16.dp)
        ) {
            items(
                items = orderedChannels.toList(),
                key = { it.id }
            ) { channel, index ->
                val isSelected = index == selectedIndex
                val isMoving = isReordering && isSelected

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(
                            if (isMoving) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            else if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent
                        )
                        .border(
                            if (isSelected) 2.dp else 0.dp,
                            MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(4.dp)
                        )
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = channel.name.take(1).ifEmpty { "?" }.uppercase()
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = channel.group.takeIf { it.isNotEmpty() } ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isMoving) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = null,
                            modifier = Modifier.align(Alignment.CenterVertically),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Text(
            text = if (isReordering) "Hoch/Runter verschieben · OK ablegen · BACK abbrechen"
            else "OK auswählen · Hoch/Runter navigieren · BACK abbrechen",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp).align(Alignment.BottomCenter)
        )
    }
}

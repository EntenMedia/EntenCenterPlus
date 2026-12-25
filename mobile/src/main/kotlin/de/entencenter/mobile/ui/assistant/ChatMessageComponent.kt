package de.entencenter.mobile.ui.assistant

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Locale

data class ChatMessage(
    val id: String,
    val type: MessageType,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false
)

enum class MessageType {
    USER, ASSISTANT
}

@Composable
fun ChatMessageComponent(
    messages: List<ChatMessage>,
    modifier: Modifier = Modifier,
    onMessageClick: ((ChatMessage) -> Unit)? = null
) {
    if (messages.isEmpty()) {
        EmptyChatState(modifier = modifier)
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = messages, key = { it.id }) { message ->
                ChatMessageItem(
                    message = message,
                    onClick = onMessageClick
                )
            }
        }
    }
}

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    onClick: ((ChatMessage) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isUser = message.type == MessageType.USER
    val containerColor = if (isUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = if (isUser) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick(message) } else Modifier),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Center
    ) {
        if (!isUser) {
            ChatMessageAvatar(message.type)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .background(containerColor, RoundedCornerShape(20.dp))
        ) {
            Text(
                text = message.text + (if (message.isStreaming) " …" else ""),
                color = contentColor,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .wrapContentWidth()
            )
            Text(
                text = formatTimestamp(message.timestamp),
                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.captionSmall,
                modifier = Modifier
                    .align(if (isUser) Alignment.End else Alignment.Start)
                    .alpha(if (isUser) 0.7f else 1f)
            )
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            ChatMessageAvatar(message.type)
        }
    }
}

@Composable
fun ChatMessageAvatar(type: MessageType) {
    val color = when (type) {
        MessageType.USER -> MaterialTheme.colorScheme.primary
        MessageType.ASSISTANT -> MaterialTheme.colorScheme.secondary
    }
    val text = when (type) {
        MessageType.USER -> "Du"
        MessageType.ASSISTANT -> "E"
    }

    Box(
        modifier = Modifier
            .size(34.dp)
            .background(color, CircleShape)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun EmptyChatState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Noch keine Nachrichten. Schreibe der Ente etwas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatTimestamp(timestamp: Long): String {
    return SimpleDateFormat("HH:mm", Locale.GERMAN).format(timestamp)
}

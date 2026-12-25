package de.entencenter.tv.ui.assistant

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.focusObserver
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.align
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Text

enum class MessageSender {
    USER, ASSISTANT
}

data class ChatMessage(
    val id: String,
    val sender: MessageSender,
    val text: String,
    val timestamp: Long
)

@Composable
fun ChatMessageComponent(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    onMessageClick: () -> Unit = {},
    onMessageLongClick: () -> Unit = {}
) {
    val isAssistant = message.sender == MessageSender.ASSISTANT
    var isFocused by remember { mutableStateOf(false) }

    val containerColor = if (isAssistant) Color(0xFF0B3D62) else Color(0xFF1E1E1E)
    val titleColor = if (isAssistant) Color(0xFF81C784) else Color(0xFF64B5F6)
    val textColor = Color.White
    val timeColor = Color(0xFF9E9E9E)
    val focusBorderColor = Color(0xFF4CAF50)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 12.dp)
            .focusable()
            .focusObserver { focused -> isFocused = focused }
            .border(
                if (isFocused) 2.dp else 0.dp,
                focusBorderColor,
                RoundedCornerShape(20.dp)
            )
            .clickable(
                onClick = onMessageClick,
                onLongClick = onMessageLongClick,
                role = androidx.compose.foundation.clickable.Role.Button
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(20.dp),
        elevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isAssistant) {
                AssistantAvatar()
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = if (isAssistant) "Enten-Assistent" else "Du",
                    style = androidx.compose.material3.TextStyle(
                        color = titleColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = message.text,
                    style = androidx.compose.material3.TextStyle(
                        color = textColor,
                        fontSize = 20.sp
                    ),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .wrapContentWidth(Alignment.Start)
                )
                Text(
                    text = formatTimestamp(message.timestamp),
                    style = androidx.compose.material3.TextStyle(
                        color = timeColor,
                        fontSize = 14.sp
                    ),
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .align(Alignment.End)
                )
            }

            if (!isAssistant) {
                UserAvatar()
            }
        }
    }
}

@Composable
private fun AssistantAvatar() {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Color(0xFF0B3D62)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "E",
            style = androidx.compose.material3.TextStyle(
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun UserAvatar() {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Color(0xFF1E1E1E)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "U",
            style = androidx.compose.material3.TextStyle(
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

private fun formatTimestamp(timestamp: Long): String {
    return java.text.SimpleDateFormat("HH:mm", java.util.Locale.GERMANY)
        .format(java.util.Date(timestamp))
}

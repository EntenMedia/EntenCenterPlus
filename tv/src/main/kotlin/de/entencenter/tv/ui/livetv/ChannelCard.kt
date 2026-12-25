package de.entencenter.tv.ui.livetv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.focusObserver
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.compose.ui.text.TextOverflow
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.tv.ui.livetv.component.ChannelLogo

@Composable
fun ChannelCard(
    channel: Channel,
    onClick: () -> Unit,
    onToggleHidden: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }

    val focusColor = Color(0xFF3B82F6)
    val cardColor = if (isSelected) Color(0xFF1E293B) else Color(0xFF0F172A)

    Card(
        modifier = modifier
            .semantics { contentDescription = "Sender ${channel.name}" }
            .clickable { onClick() }
            .focusable()
            .focusObserver { isFocused = it }
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = focusColor,
                shape = RoundedShape(8.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedShape(8.dp),
        elevation = if (isFocused) 12.dp else 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ChannelLogo(
                channel = channel,
                modifier = Modifier.size(96.dp)
            )

            Text(
                text = channel.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .wrapContentWidth(align = Alignment.CenterHorizontally),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

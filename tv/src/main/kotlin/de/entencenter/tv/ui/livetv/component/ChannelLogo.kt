package de.entencenter.tv.ui.livetv.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material.Icon
import androidx.tv.material.Icons
import androidx.tv.material.Text

@Composable
fun ChannelLogo(
    painter: Painter?,
    contentDescription: String,
    isFocused: Boolean = false,
    modifier: Modifier = Modifier,
    logoSize: Dp = 96.dp,
    placeholderText: String? = null
) {
    val focusColor = Color(0xFF03A9F4)
    val borderWidth = if (isFocused) 4.dp else 0.dp
    val innerSize = logoSize - borderWidth * 2

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(logoSize)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = borderWidth,
                    color = focusColor,
                    shape = RoundedCornerShape(8.dp)
                )
                .background(
                    color = Color(0xFF1E1E1E),
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (painter != null) {
                Image(
                    painter = painter,
                    contentDescription = contentDescription,
                    modifier = Modifier
                        .size(innerSize)
                        .clip(RoundedCornerShape(6.dp)),
                    contentScale = androidx.compose.foundation.layout.ContentScale.Fit
                )
            } else {
                Column(
                    modifier = Modifier
                        .size(innerSize)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF2C2C2C)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = "Senderlogo-Platzhalter",
                        modifier = Modifier.size(32.dp),
                        tint = Color(0xFF757575)
                    )
                    placeholderText?.let { text ->
                        Text(
                            text = text,
                            color = Color(0xFF9E9E9E),
                            fontSize = 12.sp,
                            maxLines = 2,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

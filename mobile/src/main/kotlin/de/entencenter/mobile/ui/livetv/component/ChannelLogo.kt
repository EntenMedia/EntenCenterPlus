package de.entencenter.mobile.ui.livetv.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ContentScale
import androidx.compose.foundation.layout.align
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.Shape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ChannelLogo(
    channelName: String,
    logoUrl: String? = null,
    painter: Painter? = null,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
    shape: Shape = CircleShape
) {
    val desc = contentDescription ?: channelName
    val initial = channelName.firstOrNull()?.uppercase() ?: "?"

    val hash = (logoUrl ?: channelName).hashCode().toInt()
    val color = Color(
        red = (hash and 0xFF).toFloat() / 255f,
        green = ((hash shr 8) and 0xFF).toFloat() / 255f,
        blue = ((hash shr 16) and 0xFF).toFloat() / 255f,
        alpha = 0.15f
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(color)
            .then(if (onClick != null) clickable(onClick = onClick) else Modifier)
    ) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = desc,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                colorFilter = ColorFilter.tint(Color.White)
            )
        } else {
            Surface(
                color = color,
                modifier = Modifier.fillMaxSize(),
                shape = shape
            ) {
                Text(
                    text = initial,
                    style = TextStyle(
                        fontSize = size * 0.45f,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

package de.entencenter.tv.ui.livetv.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private data class ProviderStyle(
    val label: String,
    val backgroundColor: Color,
    val textColor: Color,
    val focusBorderColor: Color,
    val width: Dp = 48.dp,
    val height: Dp = 24.dp,
    val cornerRadius: Dp = 12.dp
)

private fun providerStyle(providerId: String): ProviderStyle {
    return when (providerId.lowercase(Locale.getDefault())) {
        "ard" -> ProviderStyle(
            label = "ARD",
            backgroundColor = Color(0xFFE30A17),
            textColor = Color.White,
            focusBorderColor = Color.White
        )
        "zdf" -> ProviderStyle(
            label = "ZDF",
            backgroundColor = Color(0xFF003399),
            textColor = Color.White,
            focusBorderColor = Color.White
        )
        "pluto" -> ProviderStyle(
            label = "Pluto",
            backgroundColor = Color(0xFFF60211),
            textColor = Color.White,
            focusBorderColor = Color.White
        )
        "joyn" -> ProviderStyle(
            label = "Joyn",
            backgroundColor = Color(0xFF00AEEF),
            textColor = Color.White,
            focusBorderColor = Color.White
        )
        "zattoo" -> ProviderStyle(
            label = "Zattoo",
            backgroundColor = Color(0xFF0057B8),
            textColor = Color.White,
            focusBorderColor = Color.White
        )
        "xiaomi" -> ProviderStyle(
            label = "Xiaomi",
            backgroundColor = Color(0xFF3B3B3B),
            textColor = Color.White,
            focusBorderColor = Color.White
        )
        "m3u", "custom", "m3u8" -> ProviderStyle(
            label = "M3U",
            backgroundColor = Color(0xFF757575),
            textColor = Color.White,
            focusBorderColor = Color.White
        )
        else -> ProviderStyle(
            label = providerId.capitalize(Locale.getDefault()),
            backgroundColor = Color(0xFF616161),
            textColor = Color.White,
            focusBorderColor = Color.White
        )
    }
}

@Composable
fun ProviderBadge(
    providerId: String,
    modifier: Modifier = Modifier,
    isFocused: Boolean = false
) {
    val style = providerStyle(providerId)

    Box(
        modifier = modifier
            .size(style.width, style.height)
            .background(
                brush = SolidColor(style.backgroundColor),
                shape = RoundedCornerShape(style.cornerRadius)
            )
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = style.focusBorderColor,
                shape = RoundedCornerShape(style.cornerRadius)
            )
    ) {
        Text(
            text = style.label,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = style.textColor
            ),
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

package de.entencenter.mobile.ui.livetv.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProviderBadge(
    provider: String,
    modifier: Modifier = Modifier
) {
    val (label, color) = providerData(provider)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

private fun providerData(provider: String): Pair<String, Color> {
    return when (provider.lowercase()) {
        "ard" -> Pair("ARD", Color(0xFF0B3D91))
        "zdf" -> Pair("ZDF", Color(0xFF0B3D91))
        "pluto" -> Pair("Pluto TV", Color(0xFFFF5722))
        "joyn" -> Pair("Joyn", Color(0xFF00AEEF))
        "zattoo" -> Pair("Zattoo", Color(0xFF00579B))
        "xiaomi" -> Pair("Xiaomi TV+", Color(0xFF3DDC84))
        "m3u", "customm3u", "custom" -> Pair("M3U", Color(0xFF6C757D))
        else -> Pair(provider.replaceFirstChar { it.uppercase().toString() }, Color(0xFF6C757D))
    }
}

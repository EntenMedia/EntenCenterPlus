package de.entencenter.tv.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material.Button
import androidx.tv.material.Card
import androidx.tv.material.CardDefaults

@Composable
fun NextEpisodeCard(
    seriesTitle: String,
    episodeTitle: String,
    season: Int,
    episode: Int,
    description: String? = null,
    durationMs: Long = 0,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .clickable { onPlay() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2E))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.LinearGradient(
                            colors = listOf(Color(0xFF3A3A3C), Color(0xFF2C2C2E)),
                            start = Alignment.TopLeft,
                            end = Alignment.BottomRight
                        )
                    )
            ) {
                Text(
                    text = "▶",
                    modifier = Modifier.align(Alignment.Center),
                    color = Color(0xFF9CA3AF),
                    fontSize = 40.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Nächste Folge",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF37D07A)
                )

                Text(
                    text = seriesTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = androidx.compose.foundation.layout.Overflow.Ellipsis
                )

                Text(
                    text = "Staffel $season · Folge $episode",
                    fontSize = 14.sp,
                    color = Color(0xFF9CA3AF)
                )

                Text(
                    text = episodeTitle,
                    fontSize = 16.sp,
                    color = Color.White,
                    maxLines = 2,
                    overflow = androidx.compose.foundation.layout.Overflow.Ellipsis
                )

                description?.let {
                    Text(
                        text = it,
                        fontSize = 14.sp,
                        color = Color(0xFF9CA3AF),
                        maxLines = 2,
                        overflow = androidx.compose.foundation.layout.Overflow.Ellipsis
                    )
                }

                Text(
                    text = "Länge: ${durationMs / 60000} Min",
                    fontSize = 12.sp,
                    color = Color(0xFF9CA3AF)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Button(
                onClick = onPlay
            ) {
                Text(text = "Jetzt abspielen")
            }
        }
    }
}

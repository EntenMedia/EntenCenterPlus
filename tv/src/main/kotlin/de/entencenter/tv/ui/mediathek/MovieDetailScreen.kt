package de.entencenter.tv.ui.mediathek

import androidx.compose.foundation.focus.FocusRequester
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Movie(
    val id: String,
    val title: String,
    val originalTitle: String?,
    val overview: String,
    val releaseYear: Int?,
    val genres: List<String>,
    val fskRating: Int,
    val rating: Float?,
    val posterUrl: String?,
    val backdropUrl: String?,
    val durationMinutes: Int?,
    val isOnWatchlist: Boolean
)

@Composable
fun MovieDetailScreen(
    movie: Movie,
    onPlay: () -> Unit,
    onWatchlistToggle: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playFocusRequester = remember { FocusRequester() }
    var isWatchlisted by remember { mutableStateOf(movie.isOnWatchlist) }

    LaunchedEffect(Unit) {
        playFocusRequester.requestFocus()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0E11)),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopAppBar(
            modifier = Modifier.fillMaxWidth(),
            colors = TopAppBarDefaults.colors(containerColor = Color.Transparent),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Zurück",
                        tint = Color.White
                    )
                }
            },
            title = {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(240.dp, 360.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1A1F29))
                        .border(1.dp, Color(0xFF333844), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🎬",
                        fontSize = 80.sp,
                        color = Color(0xFF8A94A6)
                    )
                }

                FskBadge(fsk = movie.fskRating)

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                )

                movie.originalTitle?.let { original ->
                    Text(
                        text = original,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF8A94A6),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    movie.releaseYear?.let { year ->
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = movie.genres.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    movie.durationMinutes?.let { minutes ->
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$minutes Min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Bewertung",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF8A94A6)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    movie.rating?.let { rating ->
                        Text(
                            text = String.format("%.1f / 10", rating),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color.Yellow
                        )
                    } ?: run {
                        Text(
                            text = "Keine Bewertung",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .width(320.dp)
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(300.dp, 170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1A1F29)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ℹ️",
                        fontSize = 64.sp,
                        color = Color(0xFF8A94A6)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .focusRequester(playFocusRequester)
                        .width(260.dp)
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE50914),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Jetzt abspielen",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        onWatchlistToggle()
                        isWatchlisted = !isWatchlisted
                    },
                    modifier = Modifier
                        .width(260.dp)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF232936),
                        contentColor = Color.White
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isWatchlisted) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isWatchlisted) "Von Watchlist entfernen" else "Zur Watchlist hinzufügen",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Beschreibung",
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFF8A94A6),
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Text(
            text = movie.overview,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun FskBadge(fsk: Int) {
    Box(
        modifier = Modifier
            .size(48.dp, 24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Red),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "FSK $fsk",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
    }
}

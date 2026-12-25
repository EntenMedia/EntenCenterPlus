package de.entencenter.tv.ui.mediathek

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Dialog
import androidx.compose.material3.DialogProperties
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.OptIn
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import de.entencenter.core.data.image.CoverLoader
import de.entencenter.core.data.model.MediaItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicDetailScreen(
    musicItem: MediaItem,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onRate: (Float) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var showRatingDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.background(colorScheme.background),
        topBar = {
            TopAppBar(
                title = { Text(text = musicItem.displayTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = colorScheme.surfaceContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverLoader(
                    imageUrl = musicItem.coverUrl,
                    modifier = Modifier.size(240.dp),
                    contentDescription = "Cover von ${musicItem.displayTitle}"
                )

                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = musicItem.displayTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface
                    )

                    musicItem.artist?.let { artist ->
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    musicItem.album?.let { album ->
                        Text(
                            text = "Album: $album",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    musicItem.year?.let { year ->
                        Text(
                            text = "Jahr: $year",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    musicItem.durationMinutes?.let { minutes ->
                        Text(
                            text = "Dauer: ${minutes / 60} Std ${minutes % 60} Min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    musicItem.genres.takeIf { it.isNotEmpty() }?.let { genres ->
                        Text(
                            text = "Genres: ${genres.joinToString(", ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    musicItem.overview?.takeIf { it.isNotBlank() }?.let { overview ->
                        Text(
                            text = overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onPlay,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary)
                    ) {
                        Text(text = "Wiedergabe starten")
                    }

                    OutlinedButton(
                        onClick = onToggleWatchlist,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedButtonDefaults.outlinedButtonColors()
                    ) {
                        Text(
                            text = if (musicItem.isWatchlisted) {
                                "Von Watchlist entfernen"
                            } else {
                                "Zur Watchlist hinzufügen"
                            }
                        )
                    }

                    TextButton(
                        onClick = { showRatingDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextButtonDefaults.textButtonColors()
                    ) {
                        Text(text = "Bewerten")
                    }
                }
            }

            Divider(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))

            Text(
                text = "Details",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Text(
                text = "Weitere Details und Titel der Veröffentlichung werden hier angezeigt.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, bottom = 32.dp)
            )
        }
    }

    if (showRatingDialog) {
        RatingDialog(
            onDismissRequest = { showRatingDialog = false },
            onRatingSelected = { stars ->
                scope.launch {
                    onRate(stars)
                    showRatingDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RatingDialog(
    onDismissRequest: () -> Unit,
    onRatingSelected: (Float) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var selectedRating by remember { mutableStateOf(0f) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(platformStyle = DialogProperties.PlatformStyle.DEFAULT)
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .background(colorScheme.surface, RoundedCornerShape(16.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Bewertung",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
            Text(
                text = "Bitte vergeben Sie zwischen 1 und 5 Sternen.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(5) { i ->
                    val stars = (i + 1).toFloat()
                    val isSelected = selectedRating >= stars
                    Button(
                        onClick = { selectedRating = stars },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) colorScheme.primary else colorScheme.surfaceVariant,
                            contentColor = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface
                        )
                    ) {
                        Text(
                            text = "★".repeat(i + 1),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismissRequest,
                    colors = TextButtonDefaults.textButtonColors()
                ) {
                    Text(text = "Abbrechen")
                }
                Button(
                    onClick = { onRatingSelected(selectedRating) },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary)
                ) {
                    Text(text = "Speichern")
                }
            }
        }
    }
}

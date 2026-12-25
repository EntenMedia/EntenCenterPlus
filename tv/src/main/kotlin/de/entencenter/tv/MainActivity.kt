package de.entencenter.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.repository.EntenCenterRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as EntenCenterTvApp).repository
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFF59E0B),
                    onPrimary = Color(0xFF1A1200),
                    background = Color(0xFF0B1120),
                    surface = Color(0xFF0F172A),
                    surfaceVariant = Color(0xFF1E293B)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    TvHomeScreen(repository = repository)
                }
            }
        }
    }
}

@Composable
private fun TvHomeScreen(repository: EntenCenterRepository) {
    val mediaItems by repository.mediaItems.collectAsState()
    val channels by repository.channels.collectAsState()
    val nasDevices by repository.nasDevices.collectAsState()
    var selectedSection by remember { mutableIntStateOf(0) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavigationRail {
            NavigationRailItem(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                icon = { Icon(Icons.Default.VideoLibrary, contentDescription = "Mediathek") },
                label = { Text("Mediathek") }
            )
            NavigationRailItem(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                icon = { Icon(Icons.Default.LiveTv, contentDescription = "Live-TV") },
                label = { Text("Live-TV") }
            )
            NavigationRailItem(
                selected = selectedSection == 2,
                onClick = { selectedSection = 2 },
                icon = { Icon(Icons.Default.Storage, contentDescription = "NAS") },
                label = { Text("NAS") }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "EntenCenter+ TV",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )

            when (selectedSection) {
                0 -> {
                    Text("Mediathek", style = MaterialTheme.typography.titleLarge)
                    LazyRow(
                        contentPadding = PaddingValues(end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(mediaItems, key = { it.id }) { item ->
                            Card(
                                modifier = Modifier.width(240.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(item.displayTitle, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        item.genres.joinToString(" · ").ifEmpty { item.formattedDuration },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Text("Live-TV Sender", style = MaterialTheme.typography.titleLarge)
                    LazyRow(
                        contentPadding = PaddingValues(end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(channels, key = { it.id }) { ch ->
                            Card(
                                modifier = Modifier.width(220.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(ch.name, style = MaterialTheme.typography.titleMedium)
                                    Text(ch.group ?: "Live-TV", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                else -> {
                    Text("NAS-Server", style = MaterialTheme.typography.titleLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        nasDevices.forEach { device ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(device.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${device.protocol.displayName} · ${device.host}:${device.port}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

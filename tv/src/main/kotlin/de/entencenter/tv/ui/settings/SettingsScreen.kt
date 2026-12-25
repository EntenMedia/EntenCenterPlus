package de.entencenter.tv.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.tv.material.Card
import androidx.tv.material.CardDefaults
import androidx.tv.material.Text
import androidx.tv.material.TvScaffold
import androidx.tv.material.TopAppBar
import androidx.tv.material.TopAppBarDefaults
import androidx.tv.material.verticalScrollbar
import androidx.compose.material3.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import de.entencenter.tv.navigation.MainRoutes
import de.entencenter.tv.ui.player.component.OverscanSafeContainer

@Composable
fun SettingsScreen(
    navController: NavHostController = rememberNavController()
) {
    TvScaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Einstellungen") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { contentPadding ->
        OverscanSafeContainer(
            modifier = Modifier.fillMaxSize().padding(contentPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .verticalScrollbar()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Einstellungen",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                settingsItem(
                    title = "NAS & Speicher",
                    subtitle = "NAS hinzufügen, verbinden und verwalten",
                    icon = Icons.Default.Storage,
                    onClick = { navController.navigate(MainRoutes.NAS_SETTINGS) }
                )

                settingsItem(
                    title = "Player",
                    subtitle = "Equalizer, Nachtmodus, Upscaling, Untertitel",
                    icon = Icons.Default.Videocam,
                    onClick = { navController.navigate(MainRoutes.PLAYER_SETTINGS) }
                )

                settingsItem(
                    title = "Live-TV",
                    subtitle = "Sender, EPG, Anbieter-Login, M3U-Playlisten",
                    icon = Icons.Default.Tv,
                    onClick = { navController.navigate(MainRoutes.LIVE_TV_SETTINGS) }
                )

                settingsItem(
                    title = "Aufnahmen",
                    subtitle = "Aufnahmekontingente, Aufbewahrung, Zeitplan",
                    icon = Icons.Default.RecordVoiceOver,
                    onClick = { navController.navigate(MainRoutes.RECORDING_SETTINGS) }
                )

                settingsItem(
                    title = "Enten-Assistent",
                    subtitle = "KI-Empfehlungen, Sprachsteuerung, Avatar",
                    icon = Icons.Default.SmartToy,
                    onClick = { navController.navigate(MainRoutes.ASSISTANT_SETTINGS) }
                )

                settingsItem(
                    title = "Datenschutz & Sicherheit",
                    subtitle = "Profile, FSK-Altersfreigabe, Anmeldedaten",
                    icon = Icons.Default.Shield,
                    onClick = { navController.navigate(MainRoutes.PRIVACY_SETTINGS) }
                )

                settingsItem(
                    title = "Über EntenCenter+",
                    subtitle = "Version, Lizenzen, Open-Source-Komponenten",
                    icon = Icons.Default.Info,
                    onClick = { navController.navigate(MainRoutes.ABOUT_SETTINGS) }
                )
            }
        }
    }
}

@Composable
private fun settingsItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .clickable(
                role = androidx.compose.foundation.clickable.Role.Button,
                onClick = onClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

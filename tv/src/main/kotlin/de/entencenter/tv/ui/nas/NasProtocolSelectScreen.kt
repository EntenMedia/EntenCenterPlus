package de.entencenter.tv.ui.nas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.tv.material.Card
import androidx.tv.material.Text
import androidx.tv.material.TvColumnLayout
import de.entencenter.core.network.nas.NasProtocol
import de.entencenter.tv.navigation.MainRoutes
import de.entencenter.tv.ui.player.component.OverscanSafeContainer

@Composable
fun NasProtocolSelectScreen(
    navController: NavHostController,
    viewModel: NasViewModel
) {
    val protocols by viewModel.protocols.collectAsState()
    val selectedProtocol by viewModel.selectedProtocol.collectAsState()

    OverscanSafeContainer {
        TvColumnLayout(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "NAS-Protokoll auswählen",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp)
            ) {
                items(protocols, key = { it.name }) { protocol ->
                    ProtocolRow(
                        protocol = protocol,
                        isSelected = selectedProtocol == protocol,
                        onClick = {
                            viewModel.selectProtocol(protocol)
                            navController.navigate("${MainRoutes.NasSetup}/${protocol.name}")
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtocolRow(
    protocol: NasProtocol,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val icon = when (protocol) {
        NasProtocol.SMB -> Icons.Default.Folder
        NasProtocol.WEBDAV -> Icons.Default.WebAsset
        NasProtocol.FTP, NasProtocol.FTPS -> Icons.Default.Lock
        NasProtocol.SFTP -> Icons.Default.Lock
        NasProtocol.MANUFACTURER_API -> Icons.Default.Settings
        NasProtocol.UPNP_DLNA -> Icons.Default.Wifi
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable(
                enabled = true,
                onClick = onClick,
                role = Role.Button
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = protocol.name,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = protocol.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = protocol.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.Icon(
                imageVector = Icons.Default.NavigateNext,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
    }
}

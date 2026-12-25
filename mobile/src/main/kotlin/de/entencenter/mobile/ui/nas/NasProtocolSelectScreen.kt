package de.entencenter.mobile.ui.nas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Role
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import de.entencenter.core.network.nas.NasProtocol

data class NasProtocolOption(
    val protocol: NasProtocol,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val warning: String? = null,
    val isRecommended: Boolean = false
)

@Composable
fun NasProtocolSelectScreen(
    navController: NavController,
    viewModel: NasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val options = remember {
        listOf(
            NasProtocolOption(
                protocol = NasProtocol.SMB,
                title = "SMB / Windows-Freigabe",
                description = "SMB 2 oder 3. SMB1 wird aus Sicherheitsgründen abgelehnt.",
                icon = Icons.Default.NetworkWifi,
                isRecommended = true
            ),
            NasProtocolOption(
                protocol = NasProtocol.WEBDAV,
                title = "WebDAV (HTTPS)",
                description = "Verschlüsselter Webzugriff über WebDAV.",
                icon = Icons.Default.Web,
                isRecommended = false
            ),
            NasProtocolOption(
                protocol = NasProtocol.FTP,
                title = "FTP",
                description = "Unverschlüsselte Dateiübertragung. Nur im vertrauenswürdigen LAN empfohlen.",
                icon = Icons.Default.Folder,
                warning = "Unverschlüsselt",
                isRecommended = false
            ),
            NasProtocolOption(
                protocol = NasProtocol.FTPS,
                title = "FTPS",
                description = "FTP über SSL/TLS (explizit oder implizit).",
                icon = Icons.Default.Folder,
                isRecommended = false
            ),
            NasProtocolOption(
                protocol = NasProtocol.SFTP,
                title = "SFTP (SSH)",
                description = "Sichere Dateiübertragung über SSH.",
                icon = Icons.Default.Folder,
                isRecommended = false
            ),
            NasProtocolOption(
                protocol = NasProtocol.MANUFACTURER_API,
                title = "Hersteller-Schnittstelle",
                description = "DSM, QTS, TrueNAS oder ähnliche Hersteller-API.",
                icon = Icons.Default.Storage,
                isRecommended = false
            ),
            NasProtocolOption(
                protocol = NasProtocol.UPNP_DLNA,
                title = "UPnP / DLNA",
                description = "Medienquelle im lokalen Netzwerk entdecken und abspielen.",
                icon = Icons.Default.Tv,
                isRecommended = false
            ),
            NasProtocolOption(
                protocol = NasProtocol.NFS,
                title = "NFS",
                description = "Nur im lokalen Netzwerk (optional).",
                icon = Icons.Default.Storage,
                warning = "Nur LAN",
                isRecommended = false
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Protokoll auswählen") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = null
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            Text(
                text = "Wähle das Protokoll, mit dem die App auf das NAS zugreifen soll.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                items(options) { option ->
                    ProtocolCard(
                        option = option,
                        isSelected = uiState.selectedProtocol == option.protocol,
                        onClick = {
                            viewModel.selectProtocol(option.protocol)
                            navController.navigate("nas_setup")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ProtocolCard(
    option: NasProtocolOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clickable(
                enabled = true,
                onClick = onClick,
                role = Role.Button
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) colorScheme.primaryContainer else Color.Unspecified
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = option.icon,
                contentDescription = null,
                tint = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface
                )
                option.warning?.let { warning ->
                    Text(
                        text = warning,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.error
                    )
                }
                Text(
                    text = option.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = colorScheme.primary
                )
            }
        }
    }
}

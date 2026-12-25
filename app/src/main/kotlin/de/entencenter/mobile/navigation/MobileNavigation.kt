package de.entencenter.mobile.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.repository.EntenCenterRepository
import de.entencenter.mobile.ui.HomeScreen
import de.entencenter.mobile.ui.LiveTvScreen
import de.entencenter.mobile.ui.NasScreen
import de.entencenter.mobile.ui.PlayerRequest
import de.entencenter.mobile.ui.PlayerScreen
import de.entencenter.mobile.ui.RecordingsScreen
import de.entencenter.mobile.ui.SettingsScreen
import kotlinx.coroutines.launch

enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    MEDIATHEK("Mediathek", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_mediathek"),
    LIVETV("Live-TV", Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_livetv"),
    AUFNAHMEN("Aufnahmen", Icons.Filled.FiberManualRecord, Icons.Outlined.FiberManualRecord, "nav_aufnahmen"),
    NAS("NAS", Icons.Filled.Storage, Icons.Outlined.Storage, "nav_nas"),
    SETTINGS("Profil", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

@Composable
fun MobileNavigation(repository: EntenCenterRepository) {
    var activeTab by remember { mutableStateOf(AppDestination.MEDIATHEK) }
    var activePlayer by remember { mutableStateOf<PlayerRequest?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val currentPlayer = activePlayer
    if (currentPlayer != null) {
        PlayerScreen(
            request = currentPlayer,
            onBack = { activePlayer = null }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppDestination.entries.forEach { dest ->
                            val selected = activeTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        AppDestination.entries.forEach { dest ->
                            val selected = activeTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        AppDestination.MEDIATHEK -> HomeScreen(
                            repository = repository,
                            onPlay = { activePlayer = it },
                            onMessage = showMessage
                        )
                        AppDestination.LIVETV -> LiveTvScreen(
                            repository = repository,
                            onPlay = { activePlayer = it },
                            onMessage = showMessage
                        )
                        AppDestination.AUFNAHMEN -> RecordingsScreen(
                            repository = repository,
                            onMessage = showMessage
                        )
                        AppDestination.NAS -> NasScreen(
                            repository = repository,
                            onMessage = showMessage
                        )
                        AppDestination.SETTINGS -> SettingsScreen(
                            repository = repository,
                            onMessage = showMessage
                        )
                    }
                }
            }
        }
    }
}

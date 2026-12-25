package de.entencenter.mobile.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Scaffold
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomNavigation
import androidx.compose.material3.BottomNavigationItem
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

object MainRoutes {
    const val HOME = "home"
    const val LIVE_TV = "livetv"
    const val NAS = "nas"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val RECORDING = "recording"
    const val ASSISTANT = "assistant"
    const val NOTIFICATION = "notification"
    const val OFFLINE = "offline"
}

data class NasDevice(
    val id: String,
    val name: String,
    val host: String,
    val isOnline: Boolean = false
)

data class NasError(
    val message: String,
    val canRetry: Boolean = true
)

sealed class NavigationItem(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    object Home : NavigationItem(MainRoutes.HOME, "Mediathek", Icons.Default.PlayListArrow)
    object LiveTv : NavigationItem(MainRoutes.LIVE_TV, "Live-TV", Icons.Default.Tv)
    object Nas : NavigationItem(MainRoutes.NAS, "NAS", Icons.Default.NetworkWifi)
    object Profile : NavigationItem(MainRoutes.PROFILE, "Profile", Icons.Default.Person)
    object Settings : NavigationItem(MainRoutes.SETTINGS, "Einstellungen", Icons.Default.Settings)
    object Recording : NavigationItem(MainRoutes.RECORDING, "Aufnahmen", Icons.Default.Schedule)
    object Assistant : NavigationItem(MainRoutes.ASSISTANT, "Assistent", Icons.Default.SmartToy)
    object Notification : NavigationItem(MainRoutes.NOTIFICATION, "Benachrichtigungen", Icons.Default.Notifications)
    object Offline : NavigationItem(MainRoutes.OFFLINE, "Offline", Icons.Default.CloudDownload)

    companion object {
        val all: List<NavigationItem> = listOf(
            Home, LiveTv, Nas, Profile, Settings, Recording, Assistant, Notification, Offline
        )
    }
}

@Composable
fun MainScreen(
    navController: NavHostController = rememberNavController()
) {
    val viewModel: MainViewModel = hiltViewModel()
    val activity = LocalContext.current as ComponentActivity
    val windowSizeClass: WindowSizeClass = activity.calculateWindowSizeClass()
    val isTablet = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    val uiState by viewModel.uiState.collectAsState()

    val selectedDestination = uiState.selectedDestination
    val nasError = uiState.nasError
    val showNasPicker = uiState.showNasPicker
    val isLoading = uiState.isLoading
    val error = uiState.error

    if (isLoading) {
        LoadingState()
        return
    }

    if (error != null) {
        ErrorState(
            message = error,
            onRetry = { viewModel.retry() }
        )
        return
    }

    NasPickerDialog(
        visible = showNasPicker,
        nasDevices = uiState.nasDevices,
        onDismissRequest = { viewModel.hideNasPicker() },
        onNasSelected = { device -> viewModel.selectNas(device) }
    )

    NetworkErrorDialog(
        visible = nasError != null,
        error = nasError,
        onDismissRequest = { viewModel.clearNasError() },
        onRetry = { viewModel.retryNasConnection() },
        onOpenSettings = { viewModel.openNasSettings() }
    )

    if (isTablet) {
        TabletMainScreen(
            navController = navController,
            selectedDestination = selectedDestination,
            viewModel = viewModel
        )
    } else {
        PhoneMainScreen(
            navController = navController,
            selectedDestination = selectedDestination,
            viewModel = viewModel
        )
    }
}

@Composable
private fun PhoneMainScreen(
    navController: NavHostController,
    selectedDestination: NavigationItem,
    viewModel: MainViewModel
) {
    Scaffold(
        bottomBar = {
            MainBottomNavigation(
                navController = navController,
                selectedDestination = selectedDestination,
                onDestinationSelected = { viewModel.selectDestination(it) }
            )
        }
    ) {
        MainNavHost(navController = navController)
    }
}

@Composable
private fun TabletMainScreen(
    navController: NavHostController,
    selectedDestination: NavigationItem,
    viewModel: MainViewModel
) {
    val selectedIndex = NavigationItem.all.indexOf(selectedDestination)
    Row(modifier = Modifier.fillMaxSize()) {
        NavigationRail(
            modifier = Modifier.width(80.dp),
            selectedIndex = selectedIndex,
            onIndexSelected = { index ->
                if (index in NavigationItem.all.indices) {
                    viewModel.selectDestination(NavigationItem.all[index])
                }
            }
        ) {
            repeat(NavigationItem.all.size) { index ->
                val destination = NavigationItem.all[index]
                NavigationRailItem(
                    selected = index == selectedIndex,
                    onClick = { viewModel.selectDestination(destination) },
                    icon = { Icon(imageVector = destination.icon, contentDescription = destination.label) },
                    label = { Text(destination.label) }
                )
            }
        }
        Surface(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.background
        ) {
            MainNavHost(navController = navController)
        }
    }
}

@Composable
private fun MainNavHost(navController: NavHostController) {
    NavHost(navController = navController, startDestination = MainRoutes.HOME) {
        composable(MainRoutes.HOME) { HomeScreen() }
        composable(MainRoutes.LIVE_TV) { LiveTvScreen() }
        composable(MainRoutes.NAS) { NasScreen() }
        composable(MainRoutes.PROFILE) { ProfileScreen() }
        composable(MainRoutes.SETTINGS) { SettingsScreen() }
        composable(MainRoutes.RECORDING) { RecordingScreen() }
        composable(MainRoutes.ASSISTANT) { AssistantScreen() }
        composable(MainRoutes.NOTIFICATION) { NotificationScreen() }
        composable(MainRoutes.OFFLINE) { OfflineScreen() }
    }
}

@Composable
private fun MainBottomNavigation(
    navController: NavHostController,
    selectedDestination: NavigationItem,
    onDestinationSelected: (NavigationItem) -> Unit
) {
    BottomNavigation {
        NavigationItem.all.forEach { destination ->
            BottomNavigationItem(
                selected = selectedDestination == destination,
                onClick = { onDestinationSelected(destination) },
                icon = { Icon(imageVector = destination.icon, contentDescription = destination.label) },
                label = { Text(destination.label) }
            )
        }
    }
}

@Composable
private fun NasPickerDialog(
    visible: Boolean,
    nasDevices: List<NasDevice>,
    onDismissRequest: () -> Unit,
    onNasSelected: (NasDevice) -> Unit
) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("NAS auswählen") },
        text = { Text("Ein NAS-Gerät für die Mediathek wählen") },
        confirmButton = {
            TextButton(onClick = { onDismissRequest() }) {
                Text("Abbrechen")
            }
        }
    ) {
        Column {
            nasDevices.forEach { device ->
                TextButton(
                    onClick = { onNasSelected(device) }
                ) {
                    Text("${device.name} (${device.host})")
                }
            }
        }
    }
}

@Composable
private fun NetworkErrorDialog(
    visible: Boolean,
    error: NasError?,
    onDismissRequest: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit
) {
    if (!visible || error == null) return
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("NAS-Verbindungsfehler") },
        text = { Text(error.message) },
        confirmButton = {
            TextButton(onClick = { onDismissRequest() }) {
                Text("Schließen")
            }
        }
    ) {
        Row {
            Button(onClick = onRetry) {
                Text("Wiederholen")
            }
            Button(onClick = onOpenSettings) {
                Text("Einstellungen")
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Text(text = "Lädt...")
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = message)
        Button(onClick = onRetry) {
            Text("Wiederholen")
        }
    }
}

@Composable
private fun HomeScreen() = Text(text = "Mediathek")

@Composable
private fun LiveTvScreen() = Text(text = "Live-TV")

@Composable
private fun NasScreen() = Text(text = "NAS")

@Composable
private fun ProfileScreen() = Text(text = "Profile")

@Composable
private fun SettingsScreen() = Text(text = "Einstellungen")

@Composable
private fun RecordingScreen() = Text(text = "Aufnahmen")

@Composable
private fun AssistantScreen() = Text(text = "Assistent")

@Composable
private fun NotificationScreen() = Text(text = "Benachrichtigungen")

@Composable
private fun OfflineScreen() = Text(text = "Offline")

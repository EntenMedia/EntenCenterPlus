package de.entencenter.tv

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import de.entencenter.tv.R
import de.entencenter.tv.theme.EntenCenterTvTheme
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EntenCenterTvApplication : Application()

@Composable
fun EntenCenterTvApp() {
    val navController = rememberNavController()

    EntenCenterTvTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.fillMaxSize()
            ) {
                composable(route = "home") { HomeScreen(navController) }
                composable(route = "mediathek") { MediathekScreen(navController) }
                composable(route = "livetv") { LiveTvScreen(navController) }
                composable(route = "einstellungen") { SettingsScreen(navController) }
            }
        }
    }
}

@Composable
private fun HomeScreen(navController: NavHostController) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.app_name),
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.size(32.dp))
        NavigationButton(
            onClick = { navController.navigate("mediathek") },
            text = stringResource(id = R.string.mediathek)
        )
        Spacer(modifier = Modifier.size(16.dp))
        NavigationButton(
            onClick = { navController.navigate("livetv") },
            text = stringResource(id = R.string.live_tv)
        )
        Spacer(modifier = Modifier.size(16.dp))
        NavigationButton(
            onClick = { navController.navigate("einstellungen") },
            text = stringResource(id = R.string.settings)
        )
    }
}

@Composable
private fun MediathekScreen(navController: NavHostController) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.mediathek),
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.size(32.dp))
        Text(
            text = stringResource(id = R.string.mediathek_description)
        )
        Spacer(modifier = Modifier.size(32.dp))
        NavigationButton(
            onClick = { navController.popBackStack() },
            text = stringResource(id = R.string.back)
        )
    }
}

@Composable
private fun LiveTvScreen(navController: NavHostController) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.live_tv),
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.size(32.dp))
        Text(
            text = stringResource(id = R.string.live_tv_description)
        )
        Spacer(modifier = Modifier.size(32.dp))
        NavigationButton(
            onClick = { navController.popBackStack() },
            text = stringResource(id = R.string.back)
        )
    }
}

@Composable
private fun SettingsScreen(navController: NavHostController) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.settings),
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.size(32.dp))
        Text(
            text = stringResource(id = R.string.settings_description)
        )
        Spacer(modifier = Modifier.size(32.dp))
        NavigationButton(
            onClick = { navController.popBackStack() },
            text = stringResource(id = R.string.back)
        )
    }
}

@Composable
private fun NavigationButton(onClick: () -> Unit, text: String) {
    Button(
        onClick = onClick,
        modifier = Modifier.width(200.dp)
    ) {
        Text(text = text)
    }
}

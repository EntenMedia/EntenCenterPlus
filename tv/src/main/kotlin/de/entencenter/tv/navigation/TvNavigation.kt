package de.entencenter.tv.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

enum class TvScreen(val route: String, val title: String) {
    HOME("home", "Startbildschirm"),
    MEDIATHEK("mediathek", "Mediathek"),
    LIVE_TV("live-tv", "Live-TV"),
    AUFNAHMEN("aufnahmen", "Aufnahmen"),
    EINSTELLUNGEN("einstellungen", "Einstellungen"),
    PROFILE("profile", "Profile"),
    SUCHE("suche", "Suche")
}

@Composable
fun TvNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: TvScreen = TvScreen.HOME
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = startDestination.route
    ) {
        TvScreen.values().forEach { screen ->
            composable(
                route = screen.route
            ) {
                TvScreenContent(screen = screen, navController = navController)
            }
        }
    }
}

@Composable
private fun TvScreenContent(screen: TvScreen, navController: NavHostController) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = screen.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(screen.dummyItems, key = { it }) { item ->
                    TvFocusItem(
                        text = item,
                        onClick = {
                            val target = screen.routeForItem(item)
                            if (target != null) navController.navigate(target)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun TvScreen.routeForItem(item: String): String? = when (this) {
    TvScreen.HOME -> when (item) {
        "Mediathek" -> TvScreen.MEDIATHEK.route
        "Live-TV" -> TvScreen.LIVE_TV.route
        "Aufnahmen" -> TvScreen.AUFNAHMEN.route
        "Einstellungen" -> TvScreen.EINSTELLUNGEN.route
        "Profile" -> TvScreen.PROFILE.route
        "Suche" -> TvScreen.SUCHE.route
        else -> null
    }
    TvScreen.MEDIATHEK -> when (item) {
        "Filme", "Serien", "Musik", "Bilder", "Dokumente", "Sonstiges" -> TvScreen.HOME.route
        else -> null
    }
    TvScreen.LIVE_TV -> when (item) {
        "Senderübersicht", "EPG", "Eigene M3U-Playlisten", "Aufnahmen" -> TvScreen.HOME.route
        else -> null
    }
    TvScreen.AUFNAHMEN -> when (item) {
        "Aufnahme planen", "Aufnahmen verwalten", "Speicherkontingente" -> TvScreen.HOME.route
        else -> null
    }
    TvScreen.EINSTELLUNGEN -> when (item) {
        "NAS-Verbindung", "Profile", "Player-Einstellungen", "Netzwerk" -> TvScreen.HOME.route
        else -> null
    }
    TvScreen.PROFILE -> when (item) {
        "Profil 1", "Profil 2", "Neues Profil anlegen" -> TvScreen.HOME.route
        else -> null
    }
    TvScreen.SUCHE -> when (item) {
        "Suche starten", "Suchverlauf", "Favoriten" -> TvScreen.HOME.route
        else -> null
    }
}

private val TvScreen.dummyItems: List<String>
    get() = when (this) {
        TvScreen.HOME -> listOf("Mediathek", "Live-TV", "Aufnahmen", "Einstellungen", "Profile", "Suche")
        TvScreen.MEDIATHEK -> listOf("Filme", "Serien", "Musik", "Bilder", "Dokumente", "Sonstiges")
        TvScreen.LIVE_TV -> listOf("Senderübersicht", "EPG", "Eigene M3U-Playlisten", "Aufnahmen")
        TvScreen.AUFNAHMEN -> listOf("Aufnahme planen", "Aufnahmen verwalten", "Speicherkontingente")
        TvScreen.EINSTELLUNGEN -> listOf("NAS-Verbindung", "Profile", "Player-Einstellungen", "Netzwerk")
        TvScreen.PROFILE -> listOf("Profil 1", "Profil 2", "Neues Profil anlegen")
        TvScreen.SUCHE -> listOf("Suche starten", "Suchverlauf", "Favoriten")
    }

@Composable
private fun TvFocusItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    Box(
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(
                enabled = true,
                onClickLabel = text,
                onClick = onClick
            )
            .background(
                color = if (isFocused) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp)
            )
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isFocused) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.CenterStart)
        )
    }
}

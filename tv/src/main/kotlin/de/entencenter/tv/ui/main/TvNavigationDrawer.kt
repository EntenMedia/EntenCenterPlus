package de.entencenter.tv.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RectangleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Divider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState

object MainRoutes {
    const val HOME = "home"
    const val MEDIA_LIBRARY = "media_library"
    const val LIVE_TV = "live_tv"
    const val RECORDING = "recording"
    const val OFFLINE = "offline"
    const val NAS = "nas"
    const val SETTINGS = "settings"
    const val PROFILE = "profile"
    const val ASSISTANT = "assistant"
    const val NOTIFICATION = "notification"
}

object TvTheme {
    val colorScheme = ColorScheme.dark(
        primary = Color(0xFF6200EE),
        primaryContainer = Color(0xFF03DAC6),
        onPrimaryContainer = Color(0xFF000000),
        surface = Color(0xFF121212),
        onSurface = Color(0xFFFFFFFF)
    )
    val typography = Typography()
}

private data class DrawerDestination(
    val route: String,
    val label: String
)

@Composable
fun TvNavigationDrawer(
    navController: NavHostController,
    isOpen: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val drawerWidth = with(density) { 340.dp }
    val listState = rememberLazyListState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val selectedRoute = backStackEntry?.route ?: MainRoutes.HOME

    val destinations = listOf(
        DrawerDestination(MainRoutes.HOME, "Start"),
        DrawerDestination(MainRoutes.MEDIA_LIBRARY, "Mediathek"),
        DrawerDestination(MainRoutes.LIVE_TV, "Live-TV"),
        DrawerDestination(MainRoutes.RECORDING, "Aufnahmen"),
        DrawerDestination(MainRoutes.OFFLINE, "Offline"),
        DrawerDestination(MainRoutes.NAS, "NAS"),
        DrawerDestination(MainRoutes.SETTINGS, "Einstellungen"),
        DrawerDestination(MainRoutes.PROFILE, "Profile"),
        DrawerDestination(MainRoutes.ASSISTANT, "Enten-Assistent"),
        DrawerDestination(MainRoutes.NOTIFICATION, "Benachrichtigungen")
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterEnd
    ) {
        if (isOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x7F000000))
                    .clickable { onClose() }
            )
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(
                initialOffsetX = { _ -> with(density) { 340.dp.roundToPx() } },
                animationSpec = tween(150)
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { _ -> with(density) { 340.dp.roundToPx() } },
                animationSpec = tween(150)
            )
        ) {
            Surface(
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .background(TvTheme.colorScheme.surface)
                    .clipToBounds()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "EntenCenter+",
                            modifier = Modifier
                                .padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 16.dp)
                                .fillMaxWidth(),
                            style = TvTheme.typography.titleLarge,
                            color = TvTheme.colorScheme.onSurface
                        )
                    }
                    item {
                        Divider(modifier = Modifier.fillMaxWidth())
                    }
                    items(destinations) { destination ->
                        val isSelected = selectedRoute == destination.route
                        TvNavigationDrawerItem(
                            destination = destination,
                            isSelected = isSelected,
                            onClick = {
                                navController.navigate(destination.route) {
                                    launchSingleTop = true
                                }
                                onClose()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TvNavigationDrawerItem(
    destination: DrawerDestination,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isSelected) {
        if (isSelected) {
            focusRequester.requestFocus()
        }
    }

    val borderModifier = if (isSelected) {
        Modifier.border(2.dp, TvTheme.colorScheme.primary, RectangleShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .background(
                if (isSelected) TvTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .then(borderModifier)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .focusRequester(focusRequester)
            .focusable()
            .padding(vertical = 4.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = destination.label,
            style = TvTheme.typography.bodyLarge,
            color = if (isSelected) {
                TvTheme.colorScheme.onPrimaryContainer
            } else {
                TvTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

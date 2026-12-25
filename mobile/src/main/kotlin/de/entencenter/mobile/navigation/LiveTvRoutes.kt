package de.entencenter.mobile.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navArgument
import de.entencenter.mobile.ui.livetv.ChannelGridScreen
import de.entencenter.mobile.ui.livetv.ChannelListScreen
import de.entencenter.mobile.ui.livetv.CustomPlaylistEditor
import de.entencenter.mobile.ui.livetv.CustomPlaylistScreen
import de.entencenter.mobile.ui.livetv.EpgBottomSheet
import de.entencenter.mobile.ui.livetv.LiveTvScreen
import de.entencenter.mobile.ui.livetv.ProviderLoginScreen

object LiveTvRoutes {
    const val LiveTv = "livetv"
    const val ChannelList = "livetv/channel-list"
    const val ChannelGrid = "livetv/channel-grid"
    const val Player = "livetv/player"
    const val ProviderLogin = "livetv/provider-login"
    const val CustomPlaylist = "livetv/custom-playlist"
    const val CustomPlaylistEditor = "livetv/custom-playlist-editor"
    const val EpgBottomSheet = "livetv/epg-bottom-sheet"

    const val ArgProviderId = "providerId"
    const val ArgProviderName = "providerName"
    const val ArgChannelId = "channelId"
    const val ArgPlaylistId = "playlistId"
}

@Composable
fun LiveTvNavGraph(
    navController: NavHostController,
    onChannelSelected: (channelId: String, providerId: String) -> Unit,
    onLoginRequired: (providerId: String) -> Unit,
    onPlaylistSelected: (playlistId: String) -> Unit,
    onDeletePlaylist: (playlistId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val navigateToPlayer: (channelId: String, providerId: String) -> Unit = { channelId, providerId ->
        navController.navigate("${LiveTvRoutes.Player}/$channelId/$providerId")
    }

    val onChannelSelectedHandler: (channelId: String, providerId: String) -> Unit = { channelId, providerId ->
        navigateToPlayer(channelId, providerId)
        onChannelSelected(channelId, providerId)
    }

    NavHost(
        navController = navController,
        startDestination = LiveTvRoutes.LiveTv,
        modifier = modifier
    ) {
        composable(
            route = LiveTvRoutes.LiveTv
        ) {
            LiveTvScreen(
                onChannelSelected = onChannelSelectedHandler,
                onLoginRequired = onLoginRequired,
                onPlaylistSelected = onPlaylistSelected
            )
        }

        composable(
            route = LiveTvRoutes.ChannelList,
            arguments = listOf(
                navArgument(LiveTvRoutes.ArgProviderId) { type = NavType.StringType },
                navArgument(LiveTvRoutes.ArgProviderName) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val providerId = backStackEntry.arguments?.getString(LiveTvRoutes.ArgProviderId) ?: ""
            val providerName = backStackEntry.arguments?.getString(LiveTvRoutes.ArgProviderName) ?: ""
            ChannelListScreen(
                providerId = providerId,
                providerName = providerName,
                onChannelSelected = onChannelSelectedHandler,
                onLoginRequired = onLoginRequired
            )
        }

        composable(
            route = LiveTvRoutes.ChannelGrid,
            arguments = listOf(
                navArgument(LiveTvRoutes.ArgProviderId) { type = NavType.StringType },
                navArgument(LiveTvRoutes.ArgProviderName) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val providerId = backStackEntry.arguments?.getString(LiveTvRoutes.ArgProviderId) ?: ""
            val providerName = backStackEntry.arguments?.getString(LiveTvRoutes.ArgProviderName) ?: ""
            ChannelGridScreen(
                providerId = providerId,
                providerName = providerName,
                onChannelSelected = onChannelSelectedHandler,
                onLoginRequired = onLoginRequired
            )
        }

        composable(
            route = "${LiveTvRoutes.Player}/{${LiveTvRoutes.ArgChannelId}}/{${LiveTvRoutes.ArgProviderId}}"
        ) { backStackEntry ->
            val channelId = backStackEntry.arguments?.getString(LiveTvRoutes.ArgChannelId) ?: ""
            val providerId = backStackEntry.arguments?.getString(LiveTvRoutes.ArgProviderId) ?: ""
            PlayerScreen(
                channelId = channelId,
                providerId = providerId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = LiveTvRoutes.ProviderLogin,
            arguments = listOf(
                navArgument(LiveTvRoutes.ArgProviderId) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val providerId = backStackEntry.arguments?.getString(LiveTvRoutes.ArgProviderId) ?: ""
            ProviderLoginScreen(
                providerId = providerId,
                onLoginCompleted = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }

        composable(
            route = LiveTvRoutes.CustomPlaylist
        ) {
            CustomPlaylistScreen(
                onAddPlaylist = {
                    navController.navigate(LiveTvRoutes.CustomPlaylistEditor)
                },
                onEditPlaylist = { playlistId ->
                    navController.navigate("${LiveTvRoutes.CustomPlaylistEditor}/$playlistId")
                },
                onDeletePlaylist = { playlistId ->
                    onDeletePlaylist(playlistId)
                },
                onPlaylistSelected = onPlaylistSelected
            )
        }

        composable(
            route = "${LiveTvRoutes.CustomPlaylistEditor}/{${LiveTvRoutes.ArgPlaylistId}}"
        ) { backStackEntry ->
            val playlistId = backStackEntry.arguments?.getString(LiveTvRoutes.ArgPlaylistId)
            CustomPlaylistEditor(
                playlistId = playlistId,
                onSave = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }

        composable(
            route = LiveTvRoutes.EpgBottomSheet,
            arguments = listOf(
                navArgument(LiveTvRoutes.ArgChannelId) { type = NavType.StringType },
                navArgument(LiveTvRoutes.ArgProviderId) { type = NavType.StringType }
            )
        } { backStackEntry ->
            val channelId = backStackEntry.arguments?.getString(LiveTvRoutes.ArgChannelId) ?: ""
            val providerId = backStackEntry.arguments?.getString(LiveTvRoutes.ArgProviderId) ?: ""
            EpgBottomSheet(
                channelId = channelId,
                providerId = providerId,
                onClose = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun PlayerScreen(
    channelId: String,
    providerId: String,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            Text(
                text = "Live-TV: $channelId",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Anbieter: $providerId",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = onBack,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(text = "Zurück")
            }
        }
    }
}

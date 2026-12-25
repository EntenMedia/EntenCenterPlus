package de.entencenter.tv.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController

object PlayerRoutes {

    const val PLAYER = "player"
    const val PLAYER_CONTROLS_OVERLAY = "player_controls_overlay"
    const val TRACK_SELECTION_DIALOG = "track_selection_dialog"
    const val CHAPTER_LIST_OVERLAY = "chapter_list_overlay"
    const val SLEEP_TIMER_DIALOG = "sleep_timer_dialog"
    const val EQUALIZER_DIALOG = "equalizer_dialog"
    const val LIVE_TV_OVERLAY = "live_tv_overlay"
    const val NEXT_EPISODE_CARD = "next_episode_card"

    const val ARG_PLAYBACK_ITEM_ID = "playback_item_id"
    const val ARG_CHANNEL_ID = "channel_id"
    const val ARG_POSITION_MS = "position_ms"
    const val ARG_AUTO_PLAY = "auto_play"

    fun startDestination() = PLAYER
}

@Composable
fun rememberPlayerNavController() = rememberNavController()

data class Chapter(
    val id: String,
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long
)

data class Bookmark(
    val id: String,
    val title: String,
    val positionMs: Long
)

@Composable
fun PlayerNavHost(
    modifier: Modifier = Modifier,
    onPlayerReady: () -> Unit = {},
    onPlaybackCompleted: () -> Unit = {},
    onChannelChanged: (String) -> Unit = {},
    onNextEpisodeSelected: (String) -> Unit = {},
    chapters: List<Chapter> = emptyList(),
    bookmarks: List<Bookmark> = emptyList(),
    currentPositionMs: Long = 0,
    onBookmarkSelected: (Bookmark) -> Unit = {}
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = PlayerRoutes.startDestination(),
        modifier = modifier
    ) {
        composable(
            route = PlayerRoutes.PLAYER,
            arguments = listOf(
                navArgument(PlayerRoutes.ARG_PLAYBACK_ITEM_ID) { type = NavType.StringType },
                navArgument(PlayerRoutes.ARG_CHANNEL_ID) { type = NavType.StringType },
                navArgument(PlayerRoutes.ARG_POSITION_MS) { type = NavType.IntType; defaultValue = 0 },
                navArgument(PlayerRoutes.ARG_AUTO_PLAY) { type = NavType.BoolType; defaultValue = true }
            )
        ) { backStackEntry ->
            val playbackItemId = backStackEntry.arguments?.getString(PlayerRoutes.ARG_PLAYBACK_ITEM_ID)
            val channelId = backStackEntry.arguments?.getString(PlayerRoutes.ARG_CHANNEL_ID)
            val positionMs = backStackEntry.arguments?.getInt(PlayerRoutes.ARG_POSITION_MS) ?: 0
            val autoPlay = backStackEntry.arguments?.getBoolean(PlayerRoutes.ARG_AUTO_PLAY) ?: true

            PlayerScreen(
                playbackItemId = playbackItemId,
                channelId = channelId,
                positionMs = positionMs,
                autoPlay = autoPlay,
                onPlayerReady = onPlayerReady,
                onPlaybackCompleted = onPlaybackCompleted,
                onControlsOverlayRequested = { navController.navigate(PlayerRoutes.PLAYER_CONTROLS_OVERLAY) },
                onTrackSelectionRequested = { navController.navigate(PlayerRoutes.TRACK_SELECTION_DIALOG) },
                onChapterListRequested = { navController.navigate(PlayerRoutes.CHAPTER_LIST_OVERLAY) },
                onSleepTimerRequested = { navController.navigate(PlayerRoutes.SLEEP_TIMER_DIALOG) },
                onEqualizerRequested = { navController.navigate(PlayerRoutes.EQUALIZER_DIALOG) },
                onLiveTvOverlayRequested = { navController.navigate(PlayerRoutes.LIVE_TV_OVERLAY) },
                onNextEpisodeRequested = { navController.navigate(PlayerRoutes.NEXT_EPISODE_CARD) },
                onChannelChanged = onChannelChanged,
                onNextEpisodeSelected = onNextEpisodeSelected
            )
        }

        dialog(
            route = PlayerRoutes.PLAYER_CONTROLS_OVERLAY,
            arguments = emptyList()
        ) { _ ->
            PlayerControlsOverlay(
                onDismiss = { navController.popBackStack() },
                onTrackSelection = { navController.navigate(PlayerRoutes.TRACK_SELECTION_DIALOG) },
                onChapterList = { navController.navigate(PlayerRoutes.CHAPTER_LIST_OVERLAY) },
                onSleepTimer = { navController.navigate(PlayerRoutes.SLEEP_TIMER_DIALOG) },
                onEqualizer = { navController.navigate(PlayerRoutes.EQUALIZER_DIALOG) },
                onLiveTv = { navController.navigate(PlayerRoutes.LIVE_TV_OVERLAY) }
            )
        }

        dialog(
            route = PlayerRoutes.TRACK_SELECTION_DIALOG,
            arguments = emptyList()
        ) { _ ->
            TrackSelectionDialog(
                onDismiss = { navController.popBackStack() },
                onConfirm = { navController.popBackStack() }
            )
        }

        dialog(
            route = PlayerRoutes.CHAPTER_LIST_OVERLAY,
            arguments = emptyList()
        ) { _ ->
            ChapterListOverlay(
                chapters = chapters,
                bookmarks = bookmarks,
                currentPositionMs = currentPositionMs,
                onBookmarkSelected = onBookmarkSelected,
                onClose = { navController.popBackStack() }
            )
        }

        dialog(
            route = PlayerRoutes.SLEEP_TIMER_DIALOG,
            arguments = emptyList()
        ) { _ ->
            SleepTimerDialog(
                onDismiss = { navController.popBackStack() },
                onSetTimer = { navController.popBackStack() }
            )
        }

        dialog(
            route = PlayerRoutes.EQUALIZER_DIALOG,
            arguments = emptyList()
        ) { _ ->
            EqualizerDialog(
                onDismiss = { navController.popBackStack() },
                onApply = { navController.popBackStack() }
            )
        }

        dialog(
            route = PlayerRoutes.LIVE_TV_OVERLAY,
            arguments = listOf(
                navArgument(PlayerRoutes.ARG_CHANNEL_ID) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val channelId = backStackEntry.arguments?.getString(PlayerRoutes.ARG_CHANNEL_ID)
            LiveTvOverlay(
                channelId = channelId,
                onDismiss = { navController.popBackStack() },
                onChannelSelected = { channelId ->
                    navController.popBackStack()
                    onChannelChanged(channelId)
                }
            )
        }

        composable(
            route = PlayerRoutes.NEXT_EPISODE_CARD,
            arguments = listOf(
                navArgument(PlayerRoutes.ARG_PLAYBACK_ITEM_ID) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val playbackItemId = backStackEntry.arguments?.getString(PlayerRoutes.ARG_PLAYBACK_ITEM_ID)
            NextEpisodeCard(
                playbackItemId = playbackItemId,
                onDismiss = { navController.popBackStack() },
                onPlayNext = { itemId ->
                    navController.popBackStack()
                    onNextEpisodeSelected(itemId)
                }
            )
        }
    }
}

@Composable
fun PlayerScreen(
    playbackItemId: String?,
    channelId: String?,
    positionMs: Long,
    autoPlay: Boolean,
    onPlayerReady: () -> Unit,
    onPlaybackCompleted: () -> Unit,
    onControlsOverlayRequested: () -> Unit,
    onTrackSelectionRequested: () -> Unit,
    onChapterListRequested: () -> Unit,
    onSleepTimerRequested: () -> Unit,
    onEqualizerRequested: () -> Unit,
    onLiveTvOverlayRequested: () -> Unit,
    onNextEpisodeRequested: () -> Unit,
    onChannelChanged: (String) -> Unit,
    onNextEpisodeSelected: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "PlayerScreen\nItem: $playbackItemId\nChannel: $channelId\nPosition: $positionMs ms\nAutoPlay: $autoPlay",
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun PlayerControlsOverlay(
    onDismiss: () -> Unit,
    onTrackSelection: () -> Unit,
    onChapterList: () -> Unit,
    onSleepTimer: () -> Unit,
    onEqualizer: () -> Unit,
    onLiveTv: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = "PlayerControlsOverlay", modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun TrackSelectionDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = "TrackSelectionDialog", modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun ChapterListOverlay(
    chapters: List<Chapter>,
    bookmarks: List<Bookmark>,
    currentPositionMs: Long,
    onBookmarkSelected: (Bookmark) -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "ChapterListOverlay\nChapters: ${chapters.size}\nBookmarks: ${bookmarks.size}\nPosition: $currentPositionMs ms",
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun SleepTimerDialog(
    onDismiss: () -> Unit,
    onSetTimer: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = "SleepTimerDialog", modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun EqualizerDialog(
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = "EqualizerDialog", modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun LiveTvOverlay(
    channelId: String?,
    onDismiss: () -> Unit,
    onChannelSelected: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = "LiveTvOverlay\nChannel: $channelId", modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun NextEpisodeCard(
    playbackItemId: String?,
    onDismiss: () -> Unit,
    onPlayNext: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = "NextEpisodeCard\nItem: $playbackItemId", modifier = Modifier.padding(16.dp))
    }
}

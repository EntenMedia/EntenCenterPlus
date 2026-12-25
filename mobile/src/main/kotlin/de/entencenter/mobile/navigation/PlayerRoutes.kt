package de.entencenter.mobile.navigation

import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument

object PlayerRoutes {

    const val PLAYER = "player"
    const val TRACK_SELECTION_BOTTOM_SHEET = "track_selection"
    const val CHAPTER_LIST_BOTTOM_SHEET = "chapter_list"
    const val SLEEP_TIMER_BOTTOM_SHEET = "sleep_timer"
    const val EQUALIZER_BOTTOM_SHEET = "equalizer"

    const val ARG_PLAYBACK_ITEM_ID = "playback_item_id"
    const val ARG_START_POSITION_MS = "start_position_ms"
    const val ARG_AUTO_PLAY = "auto_play"
    const val ARG_SELECTED_AUDIO_TRACK_INDEX = "selected_audio_track_index"
    const val ARG_SELECTED_SUBTITLE_TRACK_INDEX = "selected_subtitle_track_index"

    fun playbackItemIdArgument() = navArgument(ARG_PLAYBACK_ITEM_ID) {
        type = NavType.StringType
        nullable = true
    }

    fun startPositionMsArgument() = navArgument(ARG_START_POSITION_MS) {
        type = NavType.LongType
        defaultValue = 0L
        nullable = true
    }

    fun autoPlayArgument() = navArgument(ARG_AUTO_PLAY) {
        type = NavType.BooleanType
        defaultValue = true
        nullable = true
    }

    fun selectedAudioTrackIndexArgument() = navArgument(ARG_SELECTED_AUDIO_TRACK_INDEX) {
        type = NavType.IntType
        defaultValue = 0
        nullable = true
    }

    fun selectedSubtitleTrackIndexArgument() = navArgument(ARG_SELECTED_SUBTITLE_TRACK_INDEX) {
        type = NavType.IntType
        defaultValue = 0
        nullable = true
    }

    fun allPlayerArguments() = listOf(
        playbackItemIdArgument(),
        startPositionMsArgument(),
        autoPlayArgument(),
        selectedAudioTrackIndexArgument(),
        selectedSubtitleTrackIndexArgument()
    )
}

fun NavGraphBuilder.playerNavigation(
    playerContent: () -> Unit,
    trackSelectionContent: () -> Unit,
    chapterListContent: () -> Unit,
    sleepTimerContent: () -> Unit,
    equalizerContent: () -> Unit
) {
    composable(
        route = PlayerRoutes.PLAYER,
        arguments = PlayerRoutes.allPlayerArguments()
    ) {
        playerContent()
    }

    dialog(
        route = PlayerRoutes.TRACK_SELECTION_BOTTOM_SHEET,
        arguments = PlayerRoutes.allPlayerArguments()
    ) {
        trackSelectionContent()
    }

    dialog(
        route = PlayerRoutes.CHAPTER_LIST_BOTTOM_SHEET,
        arguments = PlayerRoutes.allPlayerArguments()
    ) {
        chapterListContent()
    }

    dialog(
        route = PlayerRoutes.SLEEP_TIMER_BOTTOM_SHEET,
        arguments = PlayerRoutes.allPlayerArguments()
    ) {
        sleepTimerContent()
    }

    dialog(
        route = PlayerRoutes.EQUALIZER_BOTTOM_SHEET,
        arguments = PlayerRoutes.allPlayerArguments()
    ) {
        equalizerContent()
    }
}

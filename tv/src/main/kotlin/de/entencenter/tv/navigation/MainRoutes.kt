package de.entencenter.tv.navigation

import androidx.navigation.NavType
import androidx.navigation.navArgument

object MainRoutes {

    const val HOME = "home"
    const val ONBOARDING = "onboarding"
    const val PROFILE_SELECT = "profile_select"
    const val PROFILE_EDIT = "profile_edit"
    const val NAS_SETUP = "nas_setup"
    const val NAS_PROTOCOL_SELECT = "nas_protocol_select"
    const val NAS_CONNECTION_TEST = "nas_connection_test"
    const val NAS_SETTINGS = "nas_settings"
    const val SETTINGS = "settings"
    const val PLAYER_SETTINGS = "player_settings"
    const val LIVE_TV_SETTINGS = "live_tv_settings"
    const val RECORDING_LIST = "recording_list"
    const val RECORDING_SCHEDULE = "recording_schedule"
    const val QUOTA = "quota"
    const val ASSISTANT = "assistant"
    const val OFFLINE = "offline"
    const val NOTIFICATION = "notification"

    object Argument {
        const val NAS_ID = "nasId"
        const val PROFILE_ID = "profileId"
        const val NAS_ADDRESS = "nasAddress"
        const val PROTOCOL = "protocol"
        const val CHANNEL_ID = "channelId"
        const val PLAYLIST_ID = "playlistId"
        const val RECORDING_ID = "recordingId"
    }

    fun nasIdArgument() = navArgument(Argument.NAS_ID) { type = NavType.StringType }
    fun profileIdArgument() = navArgument(Argument.PROFILE_ID) { type = NavType.StringType }
    fun nasAddressArgument() = navArgument(Argument.NAS_ADDRESS) { type = NavType.StringType }
    fun protocolArgument() = navArgument(Argument.PROTOCOL) { type = NavType.StringType }
    fun channelIdArgument() = navArgument(Argument.CHANNEL_ID) { type = NavType.StringType }
    fun playlistIdArgument() = navArgument(Argument.PLAYLIST_ID) { type = NavType.StringType }
    fun recordingIdArgument() = navArgument(Argument.RECORDING_ID) { type = NavType.StringType }
}

sealed class MainDestination(val route: String) {

    object Home : MainDestination(MainRoutes.HOME)

    object Onboarding : MainDestination(MainRoutes.ONBOARDING)

    object ProfileSelect : MainDestination(MainRoutes.PROFILE_SELECT)

    data class ProfileEdit(val profileId: String? = null) : MainDestination(MainRoutes.PROFILE_EDIT)

    object NasSetup : MainDestination(MainRoutes.NAS_SETUP)

    object NasProtocolSelect : MainDestination(MainRoutes.NAS_PROTOCOL_SELECT)

    data class NasConnectionTest(val nasId: String) : MainDestination(MainRoutes.NAS_CONNECTION_TEST)

    data class NasSettings(val nasId: String) : MainDestination(MainRoutes.NAS_SETTINGS)

    object Settings : MainDestination(MainRoutes.SETTINGS)

    object PlayerSettings : MainDestination(MainRoutes.PLAYER_SETTINGS)

    object LiveTvSettings : MainDestination(MainRoutes.LIVE_TV_SETTINGS)

    object RecordingList : MainDestination(MainRoutes.RECORDING_LIST)

    object RecordingSchedule : MainDestination(MainRoutes.RECORDING_SCHEDULE)

    object Quota : MainDestination(MainRoutes.QUOTA)

    object Assistant : MainDestination(MainRoutes.ASSISTANT)

    object Offline : MainDestination(MainRoutes.OFFLINE)

    object Notification : MainDestination(MainRoutes.NOTIFICATION)
}

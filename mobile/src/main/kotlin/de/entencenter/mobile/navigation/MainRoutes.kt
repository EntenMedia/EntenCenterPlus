package de.entencenter.mobile.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHost
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.navArgument
import androidx.navigation.navDeepLink
import de.entencenter.mobile.ui.assistant.AssistantScreen
import de.entencenter.mobile.ui.assistant.AssistantViewModel
import de.entencenter.mobile.ui.auth.AuthViewModel
import de.entencenter.mobile.ui.auth.LoginScreen
import de.entencenter.mobile.ui.auth.TwoFactorScreen
import de.entencenter.mobile.ui.main.MainScreen
import de.entencenter.mobile.ui.main.MainViewModel
import de.entencenter.mobile.ui.nas.NasConnectionTestScreen
import de.entencenter.mobile.ui.nas.NasProtocolSelectScreen
import de.entencenter.mobile.ui.nas.NasSetupScreen
import de.entencenter.mobile.ui.nas.NasViewModel
import de.entencenter.mobile.ui.notification.NotificationScreen
import de.entencenter.mobile.ui.notification.NotificationViewModel
import de.entencenter.mobile.ui.offline.OfflineListScreen
import de.entencenter.mobile.ui.offline.OfflineViewModel
import de.entencenter.mobile.ui.onboarding.OnboardingScreen
import de.entencenter.mobile.ui.onboarding.OnboardingViewModel
import de.entencenter.mobile.ui.profile.ProfileEditScreen
import de.entencenter.mobile.ui.profile.ProfileSelectScreen
import de.entencenter.mobile.ui.profile.ProfileViewModel
import de.entencenter.mobile.ui.recording.QuotaScreen
import de.entencenter.mobile.ui.recording.RecordingListScreen
import de.entencenter.mobile.ui.recording.RecordingScheduleScreen
import de.entencenter.mobile.ui.recording.RecordingViewModel
import de.entencenter.mobile.ui.settings.LiveTvSettingsScreen
import de.entencenter.mobile.ui.settings.NasSettingsScreen
import de.entencenter.mobile.ui.settings.PlayerSettingsScreen
import de.entencenter.mobile.ui.settings.SettingsScreen
import de.entencenter.mobile.ui.settings.SettingsViewModel

object MainRoutes {
    const val Onboarding = "onboarding"
    const val Main = "main"
    const val NasSetup = "nas_setup"
    const val NasProtocolSelect = "nas_protocol_select"
    const val NasConnectionTest = "nas_connection_test"
    const val NasSettings = "nas_settings"
    const val NasSettingsDetail = "nas_settings_detail"
    const val ProfileSelect = "profile_select"
    const val ProfileEdit = "profile_edit"
    const val Login = "login"
    const val TwoFactor = "two_factor"
    const val Settings = "settings"
    const val PlayerSettingsDetail = "player_settings"
    const val LiveTvSettingsDetail = "live_tv_settings"
    const val RecordingList = "recording_list"
    const val RecordingSchedule = "recording_schedule"
    const val Quota = "quota"
    const val Assistant = "assistant"
    const val Notification = "notification"
    const val Offline = "offline"

    const val ArgNasId = "nas_id"
    const val ArgProfileId = "profile_id"
}

@Composable
fun MainNavGraph(
    navController: androidx.navigation.NavHostController,
    onFinishOnboarding: () -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = MainRoutes.Onboarding
    ) {
        composable(
            route = MainRoutes.Onboarding,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://onboarding" })
        ) {
            OnboardingScreen(
                viewModel = hiltViewModel<OnboardingViewModel>(),
                onFinish = onFinishOnboarding
            )
        }

        composable(
            route = MainRoutes.Main,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://main" })
        ) {
            MainScreen(
                viewModel = hiltViewModel<MainViewModel>()
            )
        }

        composable(
            route = "${MainRoutes.NasSetup}/{${MainRoutes.ArgNasId}}",
            arguments = listOf(
                navArgument(MainRoutes.ArgNasId) { type = NavType.StringType }
            ),
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://nas_setup/{nas_id}" })
        ) { backStackEntry ->
            val nasId = backStackEntry.arguments?.getString(MainRoutes.ArgNasId) ?: ""
            NasSetupScreen(
                viewModel = hiltViewModel<NasViewModel>(),
                nasId = nasId
            )
        }

        composable(
            route = MainRoutes.NasProtocolSelect,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://nas_protocol_select" })
        ) {
            NasProtocolSelectScreen(
                viewModel = hiltViewModel<NasViewModel>()
            )
        }

        composable(
            route = "${MainRoutes.NasConnectionTest}/{${MainRoutes.ArgNasId}}",
            arguments = listOf(
                navArgument(MainRoutes.ArgNasId) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val nasId = backStackEntry.arguments?.getString(MainRoutes.ArgNasId) ?: ""
            NasConnectionTestScreen(
                viewModel = hiltViewModel<NasViewModel>(),
                nasId = nasId
            )
        }

        composable(
            route = "${MainRoutes.NasSettings}/{${MainRoutes.ArgNasId}}",
            arguments = listOf(
                navArgument(MainRoutes.ArgNasId) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val nasId = backStackEntry.arguments?.getString(MainRoutes.ArgNasId) ?: ""
            NasSettingsScreen(
                viewModel = hiltViewModel<SettingsViewModel>(),
                nasId = nasId
            )
        }

        composable(
            route = MainRoutes.ProfileSelect,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://profile_select" })
        ) {
            ProfileSelectScreen(
                viewModel = hiltViewModel<ProfileViewModel>()
            )
        }

        composable(
            route = "${MainRoutes.ProfileEdit}/{${MainRoutes.ArgProfileId}}",
            arguments = listOf(
                navArgument(MainRoutes.ArgProfileId) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val profileId = backStackEntry.arguments?.getString(MainRoutes.ArgProfileId) ?: ""
            ProfileEditScreen(
                viewModel = hiltViewModel<ProfileViewModel>(),
                profileId = profileId
            )
        }

        composable(
            route = MainRoutes.Login,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://login" })
        ) {
            LoginScreen(
                viewModel = hiltViewModel<AuthViewModel>()
            )
        }

        composable(
            route = MainRoutes.TwoFactor,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://two_factor" })
        ) {
            TwoFactorScreen(
                viewModel = hiltViewModel<AuthViewModel>()
            )
        }

        composable(
            route = MainRoutes.Settings,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://settings" })
        ) {
            SettingsScreen(
                viewModel = hiltViewModel<SettingsViewModel>()
            )
        }

        composable(
            route = MainRoutes.NasSettingsDetail,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://settings/nas" })
        ) {
            NasSettingsScreen(
                viewModel = hiltViewModel<SettingsViewModel>(),
                nasId = ""
            )
        }

        composable(
            route = MainRoutes.PlayerSettingsDetail,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://settings/player" })
        ) {
            PlayerSettingsScreen(
                viewModel = hiltViewModel<SettingsViewModel>()
            )
        }

        composable(
            route = MainRoutes.LiveTvSettingsDetail,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://settings/livetv" })
        ) {
            LiveTvSettingsScreen(
                viewModel = hiltViewModel<SettingsViewModel>()
            )
        }

        composable(
            route = MainRoutes.RecordingList,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://recording" })
        ) {
            RecordingListScreen(
                viewModel = hiltViewModel<RecordingViewModel>()
            )
        }

        composable(
            route = MainRoutes.RecordingSchedule,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://recording/schedule" })
        ) {
            RecordingScheduleScreen(
                viewModel = hiltViewModel<RecordingViewModel>()
            )
        }

        composable(
            route = MainRoutes.Quota,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://recording/quota" })
        ) {
            QuotaScreen(
                viewModel = hiltViewModel<RecordingViewModel>()
            )
        }

        composable(
            route = MainRoutes.Assistant,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://assistant" })
        ) {
            AssistantScreen(
                viewModel = hiltViewModel<AssistantViewModel>()
            )
        }

        composable(
            route = MainRoutes.Notification,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://notification" })
        ) {
            NotificationScreen(
                viewModel = hiltViewModel<NotificationViewModel>()
            )
        }

        composable(
            route = MainRoutes.Offline,
            deepLinks = listOf(navDeepLink { uriPattern = "entencenter://offline" })
        ) {
            OfflineListScreen(
                viewModel = hiltViewModel<OfflineViewModel>()
            )
        }
    }
}

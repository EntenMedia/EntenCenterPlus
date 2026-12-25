package de.entencenter.mobile.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navArgument
import androidx.navigation.compose.rememberNavController
import de.entencenter.mobile.ui.mediathek.ContinueWatchingScreen
import de.entencenter.mobile.ui.mediathek.DocumentPreviewScreen
import de.entencenter.mobile.ui.mediathek.GenreFilterScreen
import de.entencenter.mobile.ui.mediathek.ImageGalleryScreen
import de.entencenter.mobile.ui.mediathek.MediaLibraryScreen
import de.entencenter.mobile.ui.mediathek.MovieDetailScreen
import de.entencenter.mobile.ui.mediathek.MusicDetailScreen
import de.entencenter.mobile.ui.mediathek.SearchScreen
import de.entencenter.mobile.ui.mediathek.SeriesDetailScreen
import de.entencenter.mobile.ui.mediathek.WatchlistScreen

object MediaLibraryRoutes {

    const val Library = "mediathek/library"
    const val Search = "mediathek/search"
    const val Watchlist = "mediathek/watchlist"
    const val ContinueWatching = "mediathek/continue-watching"
    const val GenreFilter = "mediathek/genre-filter"
    const val MovieDetail = "mediathek/movie-detail"
    const val SeriesDetail = "mediathek/series-detail"
    const val MusicDetail = "mediathek/music-detail"
    const val ImageGallery = "mediathek/image-gallery"
    const val DocumentPreview = "mediathek/document-preview"

    const val ArgMediaItemId = "mediaItemId"
    const val ArgSeriesId = "seriesId"
    const val ArgMusicId = "musicId"
    const val ArgFolderPath = "folderPath"
    const val ArgDocumentPath = "documentPath"

    fun movieDetailRoute(mediaItemId: String) = "$MovieDetail/${Uri.encode(mediaItemId)}"
    fun seriesDetailRoute(seriesId: String) = "$SeriesDetail/${Uri.encode(seriesId)}"
    fun musicDetailRoute(musicId: String) = "$MusicDetail/${Uri.encode(musicId)}"
    fun imageGalleryRoute(folderPath: String) = "$ImageGallery/${Uri.encode(folderPath)}"
    fun documentPreviewRoute(documentPath: String) = "$DocumentPreview/${Uri.encode(documentPath)}"

    @Composable
    fun rememberMediaLibraryNavController(): NavHostController = rememberNavController()

    @Composable
    fun MediaLibraryNavGraph(
        navController: NavHostController,
    ) {
        NavHost(navController = navController, startDestination = Library) {
            composable(Library) {
                MediaLibraryScreen(
                    onMovieClick = { id -> navController.navigate(movieDetailRoute(id)) },
                    onSeriesClick = { id -> navController.navigate(seriesDetailRoute(id)) },
                    onMusicClick = { id -> navController.navigate(musicDetailRoute(id)) },
                    onImageFolderClick = { path -> navController.navigate(imageGalleryRoute(path)) },
                    onDocumentClick = { path -> navController.navigate(documentPreviewRoute(path)) },
                    onSearchClick = { navController.navigate(Search) },
                    onWatchlistClick = { navController.navigate(Watchlist) },
                    onContinueWatchingClick = { navController.navigate(ContinueWatching) },
                    onGenreFilterClick = { navController.navigate(GenreFilter) }
                )
            }
            composable(Search) {
                SearchScreen(onBack = { navController.popBackStack() })
            }
            composable(Watchlist) {
                WatchlistScreen(onBack = { navController.popBackStack() })
            }
            composable(ContinueWatching) {
                ContinueWatchingScreen(onBack = { navController.popBackStack() })
            }
            composable(GenreFilter) {
                GenreFilterScreen(onBack = { navController.popBackStack() })
            }
            composable(
                "$MovieDetail/{$ArgMediaItemId}",
                arguments = listOf(navArgument(ArgMediaItemId) { type = NavType.StringType })
            ) { backStackEntry ->
                val mediaItemId = backStackEntry.arguments?.getString(ArgMediaItemId) ?: ""
                MovieDetailScreen(mediaItemId = mediaItemId, onBack = { navController.popBackStack() })
            }
            composable(
                "$SeriesDetail/{$ArgSeriesId}",
                arguments = listOf(navArgument(ArgSeriesId) { type = NavType.StringType })
            ) { backStackEntry ->
                val seriesId = backStackEntry.arguments?.getString(ArgSeriesId) ?: ""
                SeriesDetailScreen(seriesId = seriesId, onBack = { navController.popBackStack() })
            }
            composable(
                "$MusicDetail/{$ArgMusicId}",
                arguments = listOf(navArgument(ArgMusicId) { type = NavType.StringType })
            ) { backStackEntry ->
                val musicId = backStackEntry.arguments?.getString(ArgMusicId) ?: ""
                MusicDetailScreen(musicId = musicId, onBack = { navController.popBackStack() })
            }
            composable(
                "$ImageGallery/{$ArgFolderPath}",
                arguments = listOf(navArgument(ArgFolderPath) { type = NavType.StringType })
            ) { backStackEntry ->
                val folderPath = backStackEntry.arguments?.getString(ArgFolderPath) ?: ""
                ImageGalleryScreen(folderPath = folderPath, onBack = { navController.popBackStack() })
            }
            composable(
                "$DocumentPreview/{$ArgDocumentPath}",
                arguments = listOf(navArgument(ArgDocumentPath) { type = NavType.StringType })
            ) { backStackEntry ->
                val documentPath = backStackEntry.arguments?.getString(ArgDocumentPath) ?: ""
                DocumentPreviewScreen(documentPath = documentPath, onBack = { navController.popBackStack() })
            }
        }
    }
}

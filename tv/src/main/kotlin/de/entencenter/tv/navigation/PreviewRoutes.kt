package de.entencenter.tv.navigation

import androidx.navigation.NavType
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

object PreviewRoutes {

    const val ImageGallery = "preview/image_gallery"
    const val ImageDetail = "preview/image_detail"
    const val DocumentPreview = "preview/document_preview"
    const val Slideshow = "preview/slideshow"

    const val ArgFolderPath = "arg_folder_path"
    const val ArgFolderTitle = "arg_folder_title"
    const val ArgImagePath = "arg_image_path"
    const val ArgImageTitle = "arg_image_title"
    const val ArgImagePosition = "arg_image_position"
    const val ArgDocumentPath = "arg_document_path"
    const val ArgDocumentTitle = "arg_document_title"
    const val ArgDocumentPage = "arg_document_page"
    const val ArgSlideshowIntervalSeconds = "arg_slideshow_interval_seconds"
    const val ArgSlideshowRepeat = "arg_slideshow_repeat"
    const val ArgSlideshowShuffle = "arg_slideshow_shuffle"
    const val ArgSlideshowImagePaths = "arg_slideshow_image_paths"
    const val ArgSlideshowStartPosition = "arg_slideshow_start_position"

    val imageGalleryArguments = listOf(
        navArgument(ArgFolderPath) { type = NavType.StringType; nullable = true },
        navArgument(ArgFolderTitle) { type = NavType.StringType; nullable = true }
    )

    val imageDetailArguments = listOf(
        navArgument(ArgImagePath) { type = NavType.StringType; nullable = false },
        navArgument(ArgImageTitle) { type = NavType.StringType; nullable = true },
        navArgument(ArgImagePosition) { type = NavType.IntType; defaultValue = 0 }
    )

    val documentPreviewArguments = listOf(
        navArgument(ArgDocumentPath) { type = NavType.StringType; nullable = false },
        navArgument(ArgDocumentTitle) { type = NavType.StringType; nullable = true },
        navArgument(ArgDocumentPage) { type = NavType.IntType; defaultValue = 0 }
    )

    val slideshowArguments = listOf(
        navArgument(ArgSlideshowIntervalSeconds) { type = NavType.IntType; defaultValue = 5 },
        navArgument(ArgSlideshowRepeat) { type = NavType.BooleanType; defaultValue = false },
        navArgument(ArgSlideshowShuffle) { type = NavType.BooleanType; defaultValue = false },
        navArgument(ArgSlideshowImagePaths) { type = NavType.StringArrayType; defaultValue = emptyArray<String>() },
        navArgument(ArgSlideshowStartPosition) { type = NavType.IntType; defaultValue = 0 }
    )

    @Composable
    fun PreviewNavHost(
        imageGalleryScreen: @Composable (NavBackStackEntry) -> Unit,
        imageDetailScreen: @Composable (NavBackStackEntry) -> Unit,
        documentPreviewScreen: @Composable (NavBackStackEntry) -> Unit,
        slideshowScreen: @Composable (NavBackStackEntry) -> Unit,
        startDestination: String = ImageGallery
    ) {
        val navController = rememberNavController()
        NavHost(
            navController = navController,
            startDestination = startDestination
        ) {
            composable(
                route = ImageGallery,
                arguments = imageGalleryArguments
            ) { backStackEntry ->
                imageGalleryScreen(backStackEntry)
            }
            composable(
                route = ImageDetail,
                arguments = imageDetailArguments
            ) { backStackEntry ->
                imageDetailScreen(backStackEntry)
            }
            composable(
                route = DocumentPreview,
                arguments = documentPreviewArguments
            ) { backStackEntry ->
                documentPreviewScreen(backStackEntry)
            }
            composable(
                route = Slideshow,
                arguments = slideshowArguments
            ) { backStackEntry ->
                slideshowScreen(backStackEntry)
            }
        }
    }
}

val NavBackStackEntry.folderPath: String?
    get() = arguments?.getString(PreviewRoutes.ArgFolderPath)

val NavBackStackEntry.folderTitle: String?
    get() = arguments?.getString(PreviewRoutes.ArgFolderTitle)

val NavBackStackEntry.imagePath: String?
    get() = arguments?.getString(PreviewRoutes.ArgImagePath)

val NavBackStackEntry.imageTitle: String?
    get() = arguments?.getString(PreviewRoutes.ArgImageTitle)

val NavBackStackEntry.imagePosition: Int
    get() = arguments?.getInt(PreviewRoutes.ArgImagePosition) ?: 0

val NavBackStackEntry.documentPath: String?
    get() = arguments?.getString(PreviewRoutes.ArgDocumentPath)

val NavBackStackEntry.documentTitle: String?
    get() = arguments?.getString(PreviewRoutes.ArgDocumentTitle)

val NavBackStackEntry.documentPage: Int
    get() = arguments?.getInt(PreviewRoutes.ArgDocumentPage) ?: 0

val NavBackStackEntry.slideshowIntervalSeconds: Int
    get() = arguments?.getInt(PreviewRoutes.ArgSlideshowIntervalSeconds) ?: 5

val NavBackStackEntry.slideshowRepeat: Boolean
    get() = arguments?.getBoolean(PreviewRoutes.ArgSlideshowRepeat) ?: false

val NavBackStackEntry.slideshowShuffle: Boolean
    get() = arguments?.getBoolean(PreviewRoutes.ArgSlideshowShuffle) ?: false

val NavBackStackEntry.slideshowImagePaths: List<String>
    get() = arguments?.getStringArray(PreviewRoutes.ArgSlideshowImagePaths)?.toList() ?: emptyList()

val NavBackStackEntry.slideshowStartPosition: Int
    get() = arguments?.getInt(PreviewRoutes.ArgSlideshowStartPosition) ?: 0

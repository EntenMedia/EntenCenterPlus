package de.entencenter.mobile.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import de.entencenter.mobile.ui.preview.DocumentPreviewScreen
import de.entencenter.mobile.ui.preview.ImageGalleryScreen
import de.entencenter.mobile.ui.preview.SlideshowScreen

object PreviewRoutes {

    const val ImageGallery = "image_gallery"
    const val DocumentPreview = "document_preview"
    const val Slideshow = "slideshow"

    const val ArgFolderId = "folder_id"
    const val ArgImageId = "image_id"
    const val ArgDocumentId = "document_id"
    const val ArgStartIndex = "start_index"
    const val ArgSettingsJson = "settings_json"
}

fun NavGraphBuilder.previewNavigation(
    onImageSelected: (imageId: String) -> Unit = {},
    onDocumentSelected: (documentId: String) -> Unit = {},
    onSlideshowRequested: (folderId: String?, settingsJson: String?) -> Unit = {}
) {
    composable(
        route = PreviewRoutes.ImageGallery,
        arguments = listOf(
            navArgument(PreviewRoutes.ArgFolderId) { type = NavType.StringType; nullable = true },
            navArgument(PreviewRoutes.ArgStartIndex) { type = NavType.IntType; defaultValue = 0 }
        )
    ) { backStackEntry ->
        val folderId = backStackEntry.arguments?.getString(PreviewRoutes.ArgFolderId)
        val startIndex = backStackEntry.arguments?.getInt(PreviewRoutes.ArgStartIndex) ?: 0
        ImageGalleryScreen(
            folderId = folderId,
            startIndex = startIndex,
            onImageSelected = onImageSelected,
            onDocumentSelected = onDocumentSelected,
            onSlideshowRequested = onSlideshowRequested
        )
    }

    composable(
        route = PreviewRoutes.DocumentPreview,
        arguments = listOf(
            navArgument(PreviewRoutes.ArgDocumentId) { type = NavType.StringType },
            navArgument(PreviewRoutes.ArgStartIndex) { type = NavType.IntType; defaultValue = 0 }
        )
    ) { backStackEntry ->
        val documentId = backStackEntry.arguments?.getString(PreviewRoutes.ArgDocumentId) ?: ""
        val startIndex = backStackEntry.arguments?.getInt(PreviewRoutes.ArgStartIndex) ?: 0
        DocumentPreviewScreen(
            documentId = documentId,
            startIndex = startIndex
        )
    }

    composable(
        route = PreviewRoutes.Slideshow,
        arguments = listOf(
            navArgument(PreviewRoutes.ArgFolderId) { type = NavType.StringType; nullable = true },
            navArgument(PreviewRoutes.ArgSettingsJson) { type = NavType.StringType; nullable = true }
        )
    ) { backStackEntry ->
        val folderId = backStackEntry.arguments?.getString(PreviewRoutes.ArgFolderId)
        val settingsJson = backStackEntry.arguments?.getString(PreviewRoutes.ArgSettingsJson)
        SlideshowScreen(
            folderId = folderId,
            settingsJson = settingsJson
        )
    }
}

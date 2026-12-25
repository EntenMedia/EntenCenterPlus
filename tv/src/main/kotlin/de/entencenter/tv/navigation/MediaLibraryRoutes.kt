package de.entencenter.tv.navigation

import androidx.navigation.NavType
import androidx.navigation.navArgument

object MediaLibraryRoutes {

    const val MEDIA_LIBRARY = "media_library"
    const val MOVIE_DETAIL = "movie_detail"
    const val SERIES_DETAIL = "series_detail"
    const val MUSIC_DETAIL = "music_detail"
    const val IMAGE_GALLERY = "image_gallery"
    const val DOCUMENT_PREVIEW = "document_preview"
    const val SEARCH = "search"
    const val WATCHLIST = "watchlist"
    const val CONTINUE_WATCHING = "continue_watching"
    const val GENRE_FILTER = "genre_filter"

    const val ARG_MEDIA_ITEM_ID = "media_item_id"
    const val ARG_MEDIA_TYPE = "media_type"
    const val ARG_QUERY = "query"
    const val ARG_GENRE = "genre"
    const val ARG_CATEGORY = "category"

    val MOVIE_DETAIL_PATH = "$MOVIE_DETAIL/{$ARG_MEDIA_ITEM_ID}"
    val SERIES_DETAIL_PATH = "$SERIES_DETAIL/{$ARG_MEDIA_ITEM_ID}"
    val MUSIC_DETAIL_PATH = "$MUSIC_DETAIL/{$ARG_MEDIA_ITEM_ID}"
    val IMAGE_GALLERY_PATH = "$IMAGE_GALLERY/{$ARG_MEDIA_ITEM_ID}"
    val DOCUMENT_PREVIEW_PATH = "$DOCUMENT_PREVIEW/{$ARG_MEDIA_ITEM_ID}"

    fun mediaItemIdArgument() = navArgument(ARG_MEDIA_ITEM_ID) {
        type = NavType.StringType
    }

    fun queryArgument() = navArgument(ARG_QUERY) {
        type = NavType.StringType
        defaultValue = ""
    }

    fun genreArgument() = navArgument(ARG_GENRE) {
        type = NavType.StringType
        defaultValue = ""
    }

    fun categoryArgument() = navArgument(ARG_CATEGORY) {
        type = NavType.StringType
        defaultValue = ""
    }
}

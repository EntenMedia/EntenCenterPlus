package de.entencenter.core.data.repository

import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlin.Result

interface MediaRepository {

    enum class MediaCategory {
        MOVIES,
        SERIES,
        MUSIC,
        IMAGES,
        DOCUMENTS,
        OTHER
    }

    enum class MediaSort {
        DEFAULT,
        TITLE_ASC,
        TITLE_DESC,
        YEAR_ASC,
        YEAR_DESC,
        RATING_DESC,
        ADDED_DESC,
        DURATION_DESC
    }

    data class MediaPage(
        val items: List<MediaItem>,
        val totalCount: Int,
        val hasMore: Boolean
    )

    data class SeenStatus(
        val isSeen: Boolean,
        val seenAt: Long?,
        val positionMs: Long,
        val durationMs: Long
    )

    // -----------------------------------------------------------------
    // Medienkatalog
    // -----------------------------------------------------------------

    suspend fun getMediaItems(
        category: MediaCategory,
        profile: UserProfile,
        query: String? = null,
        genre: String? = null,
        initialLetter: String? = null,
        sort: MediaSort = MediaSort.DEFAULT,
        page: Int = 1,
        pageSize: Int = 50
    ): Result<MediaPage>

    suspend fun getMediaItemById(itemId: String): Result<MediaItem>

    suspend fun searchMedia(
        query: String,
        profile: UserProfile,
        category: MediaCategory? = null
    ): Result<List<MediaItem>>

    suspend fun getGenres(category: MediaCategory): Result<List<String>>

    // -----------------------------------------------------------------
    // Watchlist, Favoriten, Warteschlange
    // -----------------------------------------------------------------

    suspend fun isOnWatchlist(itemId: String, profileId: String): Result<Boolean>
    suspend fun toggleWatchlist(itemId: String, profileId: String): Result<Boolean>
    fun getWatchlist(profileId: String): Flow<List<MediaItem>>

    suspend fun isFavorite(itemId: String, profileId: String): Result<Boolean>
    suspend fun toggleFavorite(itemId: String, profileId: String): Result<Boolean>
    fun getFavorites(profileId: String): Flow<List<MediaItem>>

    suspend fun isInQueue(itemId: String, profileId: String): Result<Boolean>
    suspend fun addToQueue(itemId: String, profileId: String): Result<Boolean>
    suspend fun removeFromQueue(itemId: String, profileId: String): Result<Boolean>
    suspend fun moveInQueue(itemId: String, profileId: String, newPosition: Int): Result<Unit>
    fun getQueue(profileId: String): Flow<List<MediaItem>>

    // -----------------------------------------------------------------
    // Gesehen / Fortsetzung / Ausblenden
    // -----------------------------------------------------------------

    suspend fun getSeenStatus(itemId: String, profileId: String): Result<SeenStatus>
    suspend fun markSeen(
        itemId: String,
        profileId: String,
        seen: Boolean,
        positionMs: Long = 0,
        durationMs: Long = 0
    ): Result<Unit>
    fun getContinueWatching(profileId: String): Flow<List<MediaItem>>

    suspend fun isHidden(itemId: String, profileId: String): Result<Boolean>
    suspend fun setHidden(itemId: String, profileId: String, hidden: Boolean): Result<Unit>

    // -----------------------------------------------------------------
    // Bewertung (Sterne)
    // -----------------------------------------------------------------

    suspend fun getRating(itemId: String, profileId: String): Result<Int>
    suspend fun rateItem(itemId: String, profileId: String, stars: Int): Result<Unit>

    // -----------------------------------------------------------------
    // Metadaten
    // -----------------------------------------------------------------

    suspend fun refreshMetadata(itemId: String): Result<MediaItem>
    suspend fun searchMetadata(query: String, mediaType: String): Result<List<MediaItem>>
    suspend fun getTrailerUrl(itemId: String): Result<String>
    suspend fun updateCoverUrl(itemId: String, coverUrl: String): Result<Unit>
}

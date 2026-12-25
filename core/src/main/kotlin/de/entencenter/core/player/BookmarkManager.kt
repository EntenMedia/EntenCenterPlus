package de.entencenter.core.player

import android.content.Context
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

data class Bookmark(
    val id: Long = 0,
    val mediaItemId: String,
    val profileId: String,
    val nasId: String,
    val timestampMs: Long,
    val note: String?,
    val createdAt: Long
)

interface PlayerRepository {
    suspend fun addBookmark(bookmark: Bookmark): Long
    suspend fun removeBookmark(bookmarkId: Long): Int
    suspend fun getBookmarks(mediaItemId: String, profileId: String): List<Bookmark>
    fun observeBookmarks(mediaItemId: String, profileId: String): Flow<List<Bookmark>>
    suspend fun updateBookmarkNote(bookmarkId: Long, note: String?): Int
}

class PlayerRepositoryImpl : PlayerRepository {
    private val bookmarks = ConcurrentHashMap<Long, Bookmark>()
    private val idCounter = AtomicLong(0)

    override suspend fun addBookmark(bookmark: Bookmark): Long {
        val id = idCounter.incrementAndGet()
        val withId = bookmark.copy(id = id)
        bookmarks[id] = withId
        return id
    }

    override suspend fun removeBookmark(bookmarkId: Long): Int {
        return if (bookmarks.remove(bookmarkId) != null) 1 else 0
    }

    override suspend fun getBookmarks(mediaItemId: String, profileId: String): List<Bookmark> {
        return bookmarks.values
            .filter { it.mediaItemId == mediaItemId && it.profileId == profileId }
            .sortedBy { it.timestampMs }
            .toList()
    }

    override fun observeBookmarks(mediaItemId: String, profileId: String): Flow<List<Bookmark>> {
        return flow {
            emit(getBookmarks(mediaItemId, profileId))
        }
    }

    override suspend fun updateBookmarkNote(bookmarkId: Long, note: String?): Int {
        val existing = bookmarks[bookmarkId] ?: return 0
        bookmarks[bookmarkId] = existing.copy(note = note)
        return 1
    }
}

class ExoPlayerWrapper constructor(private val context: Context) {

    private val player: ExoPlayer = ExoPlayer.Builder(context).build()

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs)
    }

    fun release() {
        player.release()
    }

    val isPlaying: Boolean
        get() = player.isPlaying

    val playbackState: Int
        get() = player.playbackState

    fun setPlayWhenReady(playWhenReady: Boolean) {
        player.playWhenReady = playWhenReady
    }
}

class BookmarkManager constructor(
    private val context: Context,
    private val repository: PlayerRepository,
    private val playerWrapper: ExoPlayerWrapper
) {

    companion object {
        @Volatile
        private var INSTANCE: BookmarkManager? = null

        fun getInstance(
            context: Context,
            repository: PlayerRepository,
            playerWrapper: ExoPlayerWrapper
        ): BookmarkManager {
            return INSTANCE ?: synchronized(this) {
                BookmarkManager(
                    context.applicationContext,
                    repository,
                    playerWrapper
                ).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }

    suspend fun addBookmark(
        mediaItemId: String,
        profileId: String,
        nasId: String,
        timestampMs: Long,
        note: String? = null
    ): Long {
        val bookmark = Bookmark(
            mediaItemId = mediaItemId,
            profileId = profileId,
            nasId = nasId,
            timestampMs = timestampMs.coerceAtLeast(0),
            note = note,
            createdAt = System.currentTimeMillis()
        )
        return repository.addBookmark(bookmark)
    }

    suspend fun removeBookmark(bookmarkId: Long): Boolean {
        return repository.removeBookmark(bookmarkId) > 0
    }

    suspend fun getBookmarks(mediaItemId: String, profileId: String): List<Bookmark> {
        return repository.getBookmarks(mediaItemId, profileId).sortedBy { it.timestampMs }
    }

    fun observeBookmarks(mediaItemId: String, profileId: String): Flow<List<Bookmark>> {
        return repository.observeBookmarks(mediaItemId, profileId)
            .map { it.sortedBy { it.timestampMs } }
            .flowOn(Dispatchers.Default)
    }

    suspend fun jumpToBookmark(bookmark: Bookmark): Boolean {
        return withContext(Dispatchers.Main) {
            playerWrapper.seekTo(bookmark.timestampMs)
            true
        }
    }

    suspend fun jumpToBookmarkById(
        bookmarkId: Long,
        mediaItemId: String,
        profileId: String
    ): Boolean {
        val bookmark = getBookmarks(mediaItemId, profileId).firstOrNull { it.id == bookmarkId }
        return if (bookmark != null) jumpToBookmark(bookmark) else false
    }

    suspend fun getCurrentBookmark(
        mediaItemId: String,
        profileId: String,
        positionMs: Long,
        toleranceMs: Long = 5000
    ): Bookmark? {
        val bookmarks = getBookmarks(mediaItemId, profileId)
        return bookmarks.minByOrNull { Math.abs(it.timestampMs - positionMs) }
            ?.takeIf { Math.abs(it.timestampMs - positionMs) <= toleranceMs }
    }

    suspend fun hasBookmarkAt(
        mediaItemId: String,
        profileId: String,
        positionMs: Long,
        toleranceMs: Long = 5000
    ): Boolean {
        return getCurrentBookmark(mediaItemId, profileId, positionMs, toleranceMs) != null
    }

    suspend fun clearBookmarks(mediaItemId: String, profileId: String): Int {
        val bookmarks = getBookmarks(mediaItemId, profileId)
        var deleted = 0
        for (bookmark in bookmarks) {
            if (removeBookmark(bookmark.id)) {
                deleted++
            }
        }
        return deleted
    }

    suspend fun toggleBookmark(
        mediaItemId: String,
        profileId: String,
        nasId: String,
        timestampMs: Long,
        note: String? = null,
        toleranceMs: Long = 5000
    ): Boolean {
        val existing = getCurrentBookmark(mediaItemId, profileId, timestampMs, toleranceMs)
        return if (existing != null) {
            removeBookmark(existing.id)
        } else {
            addBookmark(mediaItemId, profileId, nasId, timestampMs, note) > 0
        }
    }

    suspend fun updateBookmarkNote(bookmarkId: Long, note: String?): Boolean {
        return repository.updateBookmarkNote(bookmarkId, note) > 0
    }

    suspend fun getBookmarkCount(mediaItemId: String, profileId: String): Int {
        return getBookmarks(mediaItemId, profileId).size
    }
}

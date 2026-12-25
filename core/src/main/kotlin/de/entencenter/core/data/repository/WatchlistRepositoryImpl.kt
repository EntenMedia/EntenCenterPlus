package de.entencenter.core.data.repository

import de.entencenter.core.data.local.dao.WatchlistDao
import de.entencenter.core.data.model.WatchlistItem
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Singleton
class WatchlistRepositoryImpl @Inject constructor(
    private val watchlistDao: WatchlistDao
) : WatchlistRepository {

    override suspend fun addToWatchlist(item: WatchlistItem): Long =
        withContext(Dispatchers.IO) { watchlistDao.insert(item) }

    override suspend fun addAllToWatchlist(items: List<WatchlistItem>): List<Long> =
        withContext(Dispatchers.IO) { watchlistDao.insertAll(items) }

    override suspend fun updateWatchlistItem(item: WatchlistItem): Int =
        withContext(Dispatchers.IO) { watchlistDao.update(item) }

    override suspend fun removeFromWatchlist(item: WatchlistItem): Int =
        withContext(Dispatchers.IO) { watchlistDao.delete(item) }

    override suspend fun removeFromWatchlistById(id: Long): Int =
        withContext(Dispatchers.IO) { watchlistDao.deleteById(id) }

    override suspend fun removeFromWatchlistByUserAndMedia(userId: String, mediaId: String): Int =
        withContext(Dispatchers.IO) { watchlistDao.deleteByUserAndMedia(userId, mediaId) }

    override suspend fun getWatchlistItemById(id: Long): WatchlistItem? =
        withContext(Dispatchers.IO) { watchlistDao.findById(id) }

    override suspend fun getWatchlistItemByUserAndMedia(userId: String, mediaId: String): WatchlistItem? =
        withContext(Dispatchers.IO) { watchlistDao.findByUserAndMedia(userId, mediaId) }

    override fun getWatchlist(userId: String): Flow<List<WatchlistItem>> =
        watchlistDao.findAllByUser(userId)

    override fun getWatchlistByMedia(mediaId: String): Flow<List<WatchlistItem>> =
        watchlistDao.findAllByMedia(mediaId)

    override fun getAllWatchlistItems(): Flow<List<WatchlistItem>> =
        watchlistDao.findAll()

    override suspend fun isInWatchlist(userId: String, mediaId: String): Boolean =
        withContext(Dispatchers.IO) { watchlistDao.existsForUserAndMedia(userId, mediaId) }

    override suspend fun toggleWatchlist(item: WatchlistItem): Boolean =
        withContext(Dispatchers.IO) {
            val existing = watchlistDao.findByUserAndMedia(item.userId, item.mediaId)
            if (existing != null) {
                watchlistDao.deleteById(existing.id ?: -1L)
                false
            } else {
                watchlistDao.insert(item)
                true
            }
        }

    override suspend fun clearWatchlist(userId: String): Int =
        withContext(Dispatchers.IO) {
            val items = watchlistDao.findAllByUser(userId).first()
            var deleted = 0
            for (item in items) {
                val id = item.id ?: 0L
                if (id > 0) {
                    deleted += watchlistDao.deleteById(id)
                }
            }
            deleted
        }
}

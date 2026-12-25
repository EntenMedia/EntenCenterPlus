package de.entencenter.core.data.repository

import de.entencenter.core.data.local.dao.ContinueWatchingDao
import de.entencenter.core.data.model.ContinueWatchingEntry
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class ContinueWatchingRepositoryImpl @Inject constructor(
    private val continueWatchingDao: ContinueWatchingDao
) : ContinueWatchingRepository {

    override fun getAllEntries(): Flow<List<ContinueWatchingEntry>> {
        return continueWatchingDao.findAll()
    }

    override fun getEntriesForProfile(profileId: String): Flow<List<ContinueWatchingEntry>> {
        return continueWatchingDao.findAllByProfile(profileId)
    }

    override suspend fun findById(id: String): ContinueWatchingEntry? {
        return continueWatchingDao.findById(id)
    }

    override suspend fun findByProfileAndMedia(
        profileId: String,
        mediaItemId: String
    ): ContinueWatchingEntry? {
        return continueWatchingDao.findByProfileAndMedia(profileId, mediaItemId)
    }

    override suspend fun upsert(entry: ContinueWatchingEntry): Long {
        val now = System.currentTimeMillis()
        val entryWithTimestamps = entry.copy(
            createdAt = if (entry.createdAt == 0L) now else entry.createdAt,
            updatedAt = now
        )
        return continueWatchingDao.insert(entryWithTimestamps)
    }

    override suspend fun delete(entry: ContinueWatchingEntry): Int {
        return continueWatchingDao.delete(entry)
    }

    override suspend fun deleteById(id: String): Int {
        return continueWatchingDao.deleteById(id)
    }

    override suspend fun deleteAllForProfile(profileId: String): Int {
        return continueWatchingDao.deleteAllByProfile(profileId)
    }

    override suspend fun deleteAll(): Int {
        return continueWatchingDao.deleteAll()
    }

    override suspend fun markCompleted(mediaItemId: String, profileId: String): Int {
        val now = System.currentTimeMillis()
        val existing = continueWatchingDao.findByProfileAndMedia(profileId, mediaItemId)
        return if (existing != null) {
            continueWatchingDao.update(
                existing.copy(
                    positionMs = existing.durationMs,
                    updatedAt = now
                )
            )
        } else 0
    }
}

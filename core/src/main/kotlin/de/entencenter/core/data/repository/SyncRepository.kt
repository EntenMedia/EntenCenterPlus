package de.entencenter.core.data.repository

import de.entencenter.core.data.local.dao.SyncMetadataDao
import de.entencenter.core.data.model.SyncConflict
import de.entencenter.core.data.model.SyncMetadata
import de.entencenter.core.data.model.SyncResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

@Singleton
class SyncRepository @Inject constructor(
    private val syncMetadataDao: SyncMetadataDao
) {

    enum class SyncDataType {
        CATALOG, RATINGS, PLAYBACK_POSITION, PLAY_QUEUE, USER_PROFILE, USER_RATING
    }

    enum class SyncPriority {
        HIGH, NORMAL, LOW
    }

    data class SyncRequest(
        val id: String,
        val nasId: String,
        val profileId: String,
        val dataType: SyncDataType,
        val priority: SyncPriority
    ) {
        companion object {
            fun create(
                id: String,
                nasId: String,
                profileId: String,
                dataType: SyncDataType,
                priority: SyncPriority
            ): SyncRequest = SyncRequest(id, nasId, profileId, dataType, priority)
        }
    }

    private val conflictStore = ConcurrentHashMap<String, MutableList<SyncConflict>>()

    private fun conflictKey(nasId: String, profileId: String): String = "$nasId|$profileId"

    // -----------------------------------------------------------------------
    // Beobachtbare Synchronisationsmetadaten
    // -----------------------------------------------------------------------

    fun observeSyncMetadata(nasId: String, profileId: String): Flow<List<SyncMetadata>> =
        syncMetadataDao.getByNasAndProfile(nasId, profileId)

    fun observeSyncMetadataByType(
        nasId: String,
        profileId: String,
        dataType: String
    ): Flow<SyncMetadata?> =
        syncMetadataDao.getByNasProfileAndType(nasId, profileId, dataType)

    fun observeAllSyncMetadata(): Flow<List<SyncMetadata>> =
        syncMetadataDao.getAll()

    fun observeDueForSync(olderThan: Long): Flow<List<SyncMetadata>> =
        syncMetadataDao.getDueForSync(olderThan)

    // -----------------------------------------------------------------------
    // Einmalige Abfragen (suspend)
    // -----------------------------------------------------------------------

    suspend fun getLastSyncMetadata(
        nasId: String,
        profileId: String,
        dataType: String
    ): SyncMetadata? =
        withContext(Dispatchers.IO) {
            syncMetadataDao.getByNasProfileAndType(nasId, profileId, dataType).firstOrNull()
        }
}

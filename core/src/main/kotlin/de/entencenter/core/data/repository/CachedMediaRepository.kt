package de.entencenter.core.data.repository

import de.entencenter.core.data.local.dao.CachedMediaItemDao
import de.entencenter.core.data.local.dao.SyncMetadataDao
import de.entencenter.core.data.model.CachedMediaItem
import de.entencenter.core.data.model.MediaType
import de.entencenter.core.data.model.SyncMetadata
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class CachedMediaRepository @Inject constructor(
    private val cachedMediaItemDao: CachedMediaItemDao,
    private val syncMetadataDao: SyncMetadataDao
) {

    companion object {
        private const val DATA_TYPE_CATALOG = "catalog"
    }

    // ------------------------------------------------------------------
    // Beobachtbare Abfragen (Flow)
    // ------------------------------------------------------------------

    fun getAll(): Flow<List<CachedMediaItem>> = cachedMediaItemDao.getAll()

    fun getById(id: Long): Flow<CachedMediaItem?> = cachedMediaItemDao.getById(id)

    fun getByCategory(category: String): Flow<List<CachedMediaItem>> =
        cachedMediaItemDao.getByCategory(category)

    fun search(query: String): Flow<List<CachedMediaItem>> {
        val escaped = escapeLikeQuery(query)
        return cachedMediaItemDao.search("%$escaped%")
    }

    fun getFavorites(): Flow<List<CachedMediaItem>> = cachedMediaItemDao.getFavorites()

    fun getWatched(): Flow<List<CachedMediaItem>> = cachedMediaItemDao.getWatched()

    fun getByNasAndProfile(nasId: String, profileId: String): Flow<List<CachedMediaItem>> =
        cachedMediaItemDao.getByNasAndProfile(nasId, profileId)

    fun getByGenre(genre: String): Flow<List<CachedMediaItem>> =
        cachedMediaItemDao.getByGenre(genre)

    fun getByMediaType(mediaType: MediaType): Flow<List<CachedMediaItem>> =
        cachedMediaItemDao.getAll().map { items ->
            items.filter { it.mediaType == mediaType }
        }

    // ------------------------------------------------------------------
    // Schreibvorgänge (suspend)
    // ------------------------------------------------------------------

    suspend fun insert(item: CachedMediaItem): Long = cachedMediaItemDao.insert(item)

    suspend fun insertAll(items: List<CachedMediaItem>): List<Long> =
        cachedMediaItemDao.insertAll(items)

    suspend fun update(item: CachedMediaItem): Int = cachedMediaItemDao.update(item)

    suspend fun delete(item: CachedMediaItem): Int = cachedMediaItemDao.delete(item)

    suspend fun deleteById(id: Long): Int = cachedMediaItemDao.deleteById(id)

    suspend fun deleteByNasAndProfile(nasId: String, profileId: String): Int =
        cachedMediaItemDao.deleteByNasAndProfile(nasId, profileId)

    suspend fun deleteAll(): Int = cachedMediaItemDao.deleteAll()

    // ------------------------------------------------------------------
    // NAS-Abgleich und Katalog-Refresh
    // ------------------------------------------------------------------

    /**
     * Ersetzt den lokalen Katalog für ein NAS/Profil durch die übergebene Liste
     * und speichert den Synchronisationsstand in [SyncMetadata].
     */
    suspend fun refreshCatalog(
        nasId: String,
        profileId: String,
        items: List<CachedMediaItem>,
        etag: String? = null
    ): Int {
        val now = System.currentTimeMillis()
        val syncedItems = items.map { it.markSynced(etag) }

        cachedMediaItemDao.refreshCatalog(syncedItems, nasId, profileId)

        val checksum = simpleChecksum(syncedItems.joinToString(separator = "") { it.externalId + it.updatedAt })

        return upsertSyncStatus(
            nasId = nasId,
            profileId = profileId,
            dataType = DATA_TYPE_CATALOG,
            status = SyncMetadata.SyncStatus.SUCCESS.value,
            lastSyncTimestamp = now,
            version = now,
            checksum = checksum,
            itemCount = syncedItems.size,
            errorMessage = null
        )
    }

    /**
     * Lädt den Katalog über den übergebenen [loader] und schreibt ihn in den lokalen Cache.
     * Der [loader] läuft auf [Dispatchers.Default].
     */
    suspend fun synchronizeFromNas(
        nasId: String,
        profileId: String,
        loader: suspend () -> List<CachedMediaItem>
    ): Int {
        val items = withContext(Dispatchers.Default) { loader() }
        return refreshCatalog(nasId, profileId, items)
    }

    /**
     * Protokolliert einen Synchronisationsfehler für das Katalog-Datentyp.
     */
    suspend fun markSyncError(
        nasId: String,
        profileId: String,
        errorMessage: String,
        itemCount: Int = 0
    ): Int {
        val now = System.currentTimeMillis()
        return upsertSyncStatus(
            nasId = nasId,
            profileId = profileId,
            dataType = DATA_TYPE_CATALOG,
            status = SyncMetadata.SyncStatus.FAILED.value,
            lastSyncTimestamp = now,
            version = now,
            checksum = null,
            itemCount = itemCount,
            errorMessage = errorMessage
        )
    }

    // ------------------------------------------------------------------
    // Hilfsabfragen
    // ------------------------------------------------------------------

    suspend fun count(): Int = cachedMediaItemDao.count()

    suspend fun countByNasAndProfile(nasId: String, profileId: String): Int =
        cachedMediaItemDao.countByNasAndProfile(nasId, profileId)

    suspend fun getLastUpdated(nasId: String, profileId: String): Long? =
        cachedMediaItemDao.getLastUpdated(nasId, profileId)

    fun getSyncMetadata(nasId: String, profileId: String): Flow<SyncMetadata?> =
        syncMetadataDao.getByNasProfileAndType(nasId, profileId, DATA_TYPE_CATALOG)

    // ------------------------------------------------------------------
    // Private Hilfsfunktionen
    // ------------------------------------------------------------------

    private suspend fun upsertSyncStatus(
        nasId: String,
        profileId: String,
        dataType: String,
        status: String,
        lastSyncTimestamp: Long,
        version: Long,
        checksum: String?,
        itemCount: Int,
        errorMessage: String?
    ): Int {
        val updated = syncMetadataDao.updateSyncStatus(
            nasId = nasId,
            profileId = profileId,
            dataType = dataType,
            status = status,
            lastSyncTimestamp = lastSyncTimestamp,
            version = version,
            checksum = checksum,
            itemCount = itemCount,
            errorMessage = errorMessage
        )
        return if (updated > 0) updated else {
            val metadata = SyncMetadata(
                nasId = nasId,
                profileId = profileId,
                dataType = dataType,
                status = status,
                lastSyncTimestamp = lastSyncTimestamp,
                version = version,
                checksum = checksum,
                itemCount = itemCount,
                errorMessage = errorMessage
            )
            syncMetadataDao.insert(metadata).toInt()
        }
    }

    private fun simpleChecksum(input: String): String {
        var hash: Long = 0
        for (i in input.indices) {
            hash = (31 * hash + input[i].code.toLong())
        }
        return hash.toString(16).padStart(16, '0')
    }

    private fun escapeLikeQuery(query: String): String {
        return query
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
    }
}

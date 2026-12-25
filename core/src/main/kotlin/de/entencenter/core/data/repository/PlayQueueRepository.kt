package de.entencenter.core.data.repository

import de.entencenter.core.data.local.dao.PlayQueueDao
import de.entencenter.core.data.model.PlayQueueEntry
import de.entencenter.core.data.repository.NasRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlayQueueRepository @Inject constructor(
    private val playQueueDao: PlayQueueDao,
    private val nasRepository: NasRepository
) {

    suspend fun insert(entry: PlayQueueEntry): Long = playQueueDao.insert(entry)

    suspend fun insertAll(entries: List<PlayQueueEntry>): List<Long> =
        playQueueDao.insertAll(entries)

    suspend fun update(entry: PlayQueueEntry): Int = playQueueDao.update(entry)

    suspend fun updateAll(entries: List<PlayQueueEntry>): Int =
        playQueueDao.updateAll(entries)

    suspend fun delete(entry: PlayQueueEntry): Int = playQueueDao.delete(entry)

    suspend fun deleteAll(entries: List<PlayQueueEntry>): Int =
        playQueueDao.deleteAll(entries)

    suspend fun deleteAll(): Int = playQueueDao.deleteAll()

    suspend fun deleteById(id: Long): Int = playQueueDao.deleteById(id)

    suspend fun deleteAllForProfile(profileId: String, nasId: String): Int =
        playQueueDao.deleteAllForProfile(profileId, nasId)

    fun getAllForProfile(profileId: String, nasId: String): Flow<List<PlayQueueEntry>> =
        playQueueDao.getAllForProfile(profileId, nasId)

    suspend fun loadAllForProfile(profileId: String, nasId: String): List<PlayQueueEntry> =
        playQueueDao.loadAllForProfile(profileId, nasId)

    suspend fun getById(id: Long): PlayQueueEntry? = playQueueDao.getById(id)

    suspend fun getByMediaItem(
        profileId: String,
        nasId: String,
        mediaItemId: String
    ): PlayQueueEntry? =
        playQueueDao.getByMediaItem(profileId, nasId, mediaItemId)

    suspend fun updatePosition(id: Long, newPosition: Int): Int =
        playQueueDao.updatePosition(id, newPosition)

    suspend fun reorderQueue(profileId: String, nasId: String, orderedIds: List<Long>) {
        playQueueDao.reorderQueue(profileId, nasId, orderedIds)
    }

    suspend fun countForProfile(profileId: String, nasId: String): Int =
        playQueueDao.countForProfile(profileId, nasId)

    /**
     * Fügt einen Eintrag an das Ende der Warteschlange an, sofern der Medienartikel noch nicht
     * enthalten ist. Gibt die ID des vorhandenen oder neu eingefügten Eintrags zurück.
     */
    suspend fun appendIfAbsent(
        profileId: String,
        nasId: String,
        entry: PlayQueueEntry
    ): Long {
        val existing = playQueueDao.getByMediaItem(profileId, nasId, entry.mediaItemId)
        if (existing != null) {
            return existing.id
        }
        val current = playQueueDao.loadAllForProfile(profileId, nasId)
        val nextPosition = (current.maxOfOrNull { it.position } ?: -1) + 1
        return playQueueDao.insert(
            entry.copy(profileId = profileId, nasId = nasId, position = nextPosition)
        )
    }

    /**
     * Verschiebt einen bestehenden Eintrag auf eine neue Position in der Warteschlange.
     * Alle betroffenen Positionen werden neu vergeben, sodass keine Duplikate entstehen.
     */
    suspend fun moveToPosition(id: Long, newPosition: Int): Int {
        val entry = playQueueDao.getById(id) ?: return 0
        val profileId = entry.profileId
        val nasId = entry.nasId
        val queue = playQueueDao.loadAllForProfile(profileId, nasId).toMutableList()
        val index = queue.indexOfFirst { it.id == id }
        if (index < 0) return 0
        val moved = queue.removeAt(index)
        val targetIndex = newPosition.coerceIn(0, queue.size)
        queue.add(targetIndex, moved)
        val orderedIds = queue.map { it.id }
        playQueueDao.reorderQueue(profileId, nasId, orderedIds)
        return queue.size
    }

    /**
     * Liefert den nächsten Eintrag nach der angegebenen Position oder null, falls kein weiterer vorhanden ist.
     */
    suspend fun getNext(
        profileId: String,
        nasId: String,
        currentPosition: Int
    ): PlayQueueEntry? {
        val queue = playQueueDao.loadAllForProfile(profileId, nasId)
        return queue.firstOrNull { it.position > currentPosition }
    }

    /**
     * Liefert den vorherigen Eintrag vor der angegebenen Position oder null, falls kein weiterer vorhanden ist.
     */
    suspend fun getPrevious(
        profileId: String,
        nasId: String,
        currentPosition: Int
    ): PlayQueueEntry? {
        val queue = playQueueDao.loadAllForProfile(profileId, nasId)
        return queue.asReversed().firstOrNull { it.position < currentPosition }
    }

    /**
     * Liefert den ersten Eintrag der Warteschlange oder null, falls die Warteschlange leer ist.
     */
    suspend fun getFirst(profileId: String, nasId: String): PlayQueueEntry? {
        val queue = playQueueDao.loadAllForProfile(profileId, nasId)
        return queue.firstOrNull()
    }

    /**
     * Prüft, ob ein Medienartikel bereits in der Warteschlange enthalten ist.
     */
    suspend fun contains(
        profileId: String,
        nasId: String,
        mediaItemId: String
    ): Boolean = playQueueDao.getByMediaItem(profileId, nasId, mediaItemId) != null

    /**
     * Gleicht die lokale Warteschlange mit dem NAS ab und gibt die konsolidierte Warteschlange zurück.
     * Der Abgleich wird über das NasRepository an den NAS-Abgleich (SyncManager) delegiert.
     */
    suspend fun syncPlayQueue(nasId: String, profileId: String): List<PlayQueueEntry> {
        val localQueue = playQueueDao.loadAllForProfile(profileId, nasId)
        return nasRepository.syncPlayQueue(nasId, profileId, localQueue)
    }
}

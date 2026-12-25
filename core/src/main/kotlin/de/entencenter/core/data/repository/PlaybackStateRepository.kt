package de.entencenter.core.data.repository

import de.entencenter.core.data.local.dao.PlaybackPositionDao
import de.entencenter.core.data.model.PlaybackPosition
import de.entencenter.core.data.model.SyncResult
import de.entencenter.core.data.sync.SyncManager
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

@Singleton
class PlaybackStateRepository @Inject constructor(
    private val playbackPositionDao: PlaybackPositionDao,
    private val syncManager: SyncManager
) {

    /**
     * Speichert oder aktualisiert die Wiedergabeposition für ein Medienitem eines Profils.
     * Gibt den gespeicherten [PlaybackPosition] zurück.
     */
    suspend fun savePosition(
        profileId: String,
        mediaItemId: String,
        nasId: String,
        positionMs: Long,
        durationMs: Long,
        isCompleted: Boolean
    ): PlaybackPosition {
        val now = System.currentTimeMillis()
        val existing = playbackPositionDao.getPlaybackPosition(profileId, mediaItemId)
        val maxDuration = durationMs.coerceAtLeast(0)
        val clampedPosition = if (maxDuration > 0) positionMs.coerceIn(0, maxDuration) else positionMs.coerceAtLeast(0)

        val position = if (existing != null) {
            existing.copy(
                positionMs = clampedPosition,
                durationMs = maxDuration,
                isCompleted = isCompleted,
                lastPlayedAt = now,
                updatedAt = now
            )
        } else {
            PlaybackPosition(
                id = 0L,
                profileId = profileId,
                mediaItemId = mediaItemId,
                nasId = nasId,
                positionMs = clampedPosition,
                durationMs = maxDuration,
                lastPlayedAt = now,
                isCompleted = isCompleted,
                createdAt = now,
                updatedAt = now
            )
        }

        playbackPositionDao.insert(position)
        return playbackPositionDao.getPlaybackPosition(profileId, mediaItemId) ?: position
    }

    /**
     * Gibt die gespeicherte Wiedergabeposition für ein Profil und Medienitem zurück.
     */
    suspend fun getPosition(profileId: String, mediaItemId: String): PlaybackPosition? =
        playbackPositionDao.getPlaybackPosition(profileId, mediaItemId)

    /**
     * Gibt alle Wiedergabestände eines Profils als Fluss zurück.
     */
    fun getAllForProfile(profileId: String): Flow<List<PlaybackPosition>> =
        playbackPositionDao.getAllForProfile(profileId)

    /**
     * Gibt alle unvollständigen Wiedergabestände eines Profils zurück (Weiterschauen).
     */
    fun getIncompleteForProfile(profileId: String): Flow<List<PlaybackPosition>> =
        playbackPositionDao.getIncompleteForProfile(profileId)

    /**
     * Gibt alle Wiedergabestände für ein Profil und NAS zurück.
     */
    fun getAllForProfileAndNas(profileId: String, nasId: String): Flow<List<PlaybackPosition>> =
        playbackPositionDao.getAllForProfileAndNas(profileId, nasId)

    /**
     * Gibt alle Wiedergabestände für ein Medienitem über alle Profile hinweg zurück.
     */
    suspend fun getAllForMedia(mediaItemId: String): List<PlaybackPosition> =
        playbackPositionDao.getAllForMedia(mediaItemId)

    /**
     * Markiert ein Medienitem als abgeschlossen oder nicht abgeschlossen.
     */
    suspend fun markCompleted(profileId: String, mediaItemId: String, completed: Boolean) {
        val existing = playbackPositionDao.getPlaybackPosition(profileId, mediaItemId) ?: return
        val now = System.currentTimeMillis()
        playbackPositionDao.update(
            existing.copy(
                isCompleted = completed,
                lastPlayedAt = now,
                updatedAt = now
            )
        )
    }

    /**
     * Aktualisiert die aktuelle Wiedergabeposition ohne den Abschlussstatus zu ändern.
     */
    suspend fun updatePosition(
        profileId: String,
        mediaItemId: String,
        positionMs: Long,
        durationMs: Long
    ) {
        val existing = playbackPositionDao.getPlaybackPosition(profileId, mediaItemId) ?: return
        val now = System.currentTimeMillis()
        val maxDuration = durationMs.coerceAtLeast(0)
        val clampedPosition = if (maxDuration > 0) positionMs.coerceIn(0, maxDuration) else positionMs.coerceAtLeast(0)
        playbackPositionDao.update(
            existing.copy(
                positionMs = clampedPosition,
                durationMs = maxDuration,
                lastPlayedAt = now,
                updatedAt = now
            )
        )
    }

    /**
     * Löscht die Wiedergabeposition für ein Profil und Medienitem.
     */
    suspend fun deletePosition(profileId: String, mediaItemId: String) {
        playbackPositionDao.getPlaybackPosition(profileId, mediaItemId)?.let { playbackPositionDao.delete(it) }
    }

    /**
     * Löscht alle Wiedergabestände eines Profils.
     */
    suspend fun deleteAllForProfile(profileId: String) {
        playbackPositionDao.deleteAllForProfile(profileId)
    }

    /**
     * Löscht alle Wiedergabestände für ein Medienitem.
     */
    suspend fun deleteAllForMedia(mediaItemId: String) {
        playbackPositionDao.deleteAllForMedia(mediaItemId)
    }

    /**
     * Gibt Kandidaten für "Weiterschauen" zurück, sortiert nach zuletzt abgespielt.
     * Nur unvollständige Einträge mit Position größer 0 werden berücksichtigt.
     */
    suspend fun getResumeCandidates(profileId: String, limit: Int = 20): List<PlaybackPosition> {
        val all = playbackPositionDao.getAllForProfile(profileId).first()
        return all
            .filter { !it.isCompleted && it.durationMs > 0 && it.positionMs > 0 }
            .sortedByDescending { it.lastPlayedAt }
            .take(limit.coerceAtLeast(1))
    }

    /**
     * Synchronisiert die Wiedergabepositionen für ein NAS und ein Profil mit dem NAS/Server.
     * Delegiert an den [SyncManager].
     */
    suspend fun syncPlaybackPositions(nasId: String, profileId: String): SyncResult {
        return syncManager.syncPlaybackPositions(nasId, profileId)
    }
}

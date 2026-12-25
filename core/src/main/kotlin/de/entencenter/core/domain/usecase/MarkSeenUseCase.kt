package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.repository.ContinueWatchingRepository
import de.entencenter.core.data.repository.MediaLibraryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class MarkSeenUseCase @Inject constructor(
    private val mediaLibraryRepository: MediaLibraryRepository,
    private val continueWatchingRepository: ContinueWatchingRepository
) {

    /**
     * Markiert ein Medienobjekt als gesehen oder ungesehen.
     *
     * Bei [seen] = true wird das Seen-Datum gesetzt und ein eventueller
     * Weiterschauen-Eintrag entfernt. Bei [seen] = false wird das
     * Seen-Datum entfernt und ein Weiterschauen-Eintrag mit der aktuellen
     * Wiedergabeposition erstellt oder aktualisiert.
     *
     * @param mediaItemId ID des Medienobjekts
     * @param seen true = gesehen, false = ungesehen
     * @param profileId ID des aktiven Benutzerprofils
     * @return das aktualisierte Medienobjekt
     * @throws IllegalStateException wenn das Medienobjekt nicht existiert
     */
    suspend fun execute(mediaItemId: String, seen: Boolean, profileId: String): MediaItem {
        val item = mediaLibraryRepository.getMediaItem(mediaItemId)
            ?: throw IllegalStateException("Medienobjekt mit ID $mediaItemId nicht gefunden.")

        val updatedItem = item.markSeen(seen)
        mediaLibraryRepository.updateMediaItem(updatedItem)

        if (seen) {
            continueWatchingRepository.delete(mediaItemId)
        } else if (updatedItem.playPositionMs > 0) {
            val entry = ContinueWatchingEntry(
                id = mediaItemId,
                mediaItemId = mediaItemId,
                title = updatedItem.displayTitle,
                positionMs = updatedItem.playPositionMs,
                durationMs = updatedItem.durationMs,
                updatedAt = System.currentTimeMillis(),
                profileId = profileId
            )
            continueWatchingRepository.upsert(entry)
        } else {
            continueWatchingRepository.delete(mediaItemId)
        }

        return updatedItem
    }

    /**
     * Beobachtet den Gesehen-Status eines Medienobjekts.
     */
    fun observeSeenStatus(mediaItemId: String): Flow<Boolean> =
        mediaLibraryRepository.observeMediaItem(mediaItemId)
            .map { it?.isSeen == true }

    /**
     * Beobachtet das vollständige Medienobjekt.
     */
    fun observeMediaItem(mediaItemId: String): Flow<MediaItem?> =
        mediaLibraryRepository.observeMediaItem(mediaItemId)
}

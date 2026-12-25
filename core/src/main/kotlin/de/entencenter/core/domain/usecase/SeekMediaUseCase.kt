package de.entencenter.core.domain.usecase

import de.entencenter.core.service.PlayerConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Springt zu einer bestimmten Position im aktuellen Medium.
 *
 * @param positionMs Zielposition in Millisekunden. Muss >= 0 sein.
 * @throws IllegalStateException wenn keine Verbindung zum Player besteht oder kein Medium geladen ist.
 */
class SeekMediaUseCase(private val playerConnection: PlayerConnection) {

    suspend operator fun invoke(positionMs: Long) {
        require(positionMs >= 0) { "Seek-Position darf nicht negativ sein: $positionMs ms" }

        withContext(Dispatchers.Main) {
            playerConnection.seekTo(positionMs)
        }
    }
}

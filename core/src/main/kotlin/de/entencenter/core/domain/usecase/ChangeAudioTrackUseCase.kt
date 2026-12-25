package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.AudioTrackInfo
import de.entencenter.core.data.repository.PlayerRepository
import de.entencenter.core.service.PlayerConnection
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Wechselt die aktive Tonspur während der Wiedergabe im internen Media3-Player.
 *
 * Die Auswahl wird über [PlayerConnection] an den Player-Service weitergeleitet und
 * anschließend über [PlayerRepository] dauerhaft für das aktuelle Medium/profil gespeichert.
 */
class ChangeAudioTrackUseCase(
    private val playerConnection: PlayerConnection,
    private val playerRepository: PlayerRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend operator fun invoke(track: AudioTrackInfo): Result {
        return withContext(dispatcher) {
            try {
                playerConnection.selectAudioTrack(track)
                playerRepository.saveSelectedAudioTrack(track)
                Result.Success(track)
            } catch (e: Exception) {
                Result.Error(e.message ?: "Tonspur konnte nicht gewechselt werden")
            }
        }
    }

    sealed class Result {
        data class Success(val track: AudioTrackInfo) : Result()
        data class Error(val message: String) : Result()
    }
}

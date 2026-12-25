package de.entencenter.core.domain.usecase

import de.entencenter.core.data.repository.PlayerRepository
import de.entencenter.core.service.PlayerConnection

/**
 * Metadaten zu einer verfügbaren Untertitelspur während der Wiedergabe.
 */
data class SubtitleTrackInfo(
    val id: String,
    val language: String,
    val languageCode: String,
    val name: String?,
    val mimeType: String?,
    val isSelected: Boolean = false,
    val trackIndex: Int = -1
)

/**
 * Wechselt die aktive Untertitelspur während der Wiedergabe oder blendet Untertitel aus.
 *
 * Übergeben Sie eine [SubtitleTrackInfo], um eine Spur zu aktivieren, oder `null`, um
 * Untertitel auszublenden. Die Auswahl wird im [PlayerRepository] persistiert und über
 * [PlayerConnection] an den laufenden Media3-Player weitergeleitet.
 */
class ChangeSubtitleTrackUseCase constructor(
    private val playerRepository: PlayerRepository,
    private val playerConnection: PlayerConnection
) {

    /**
     * Setzt die aktive Untertitelspur.
     *
     * @param track Die gewünschte Untertitelspur oder `null`, um Untertitel zu deaktivieren.
     */
    suspend fun execute(track: SubtitleTrackInfo?) {
        playerConnection.setSubtitleTrack(track)
        playerRepository.saveSubtitleTrackPreference(track)
    }

    /** Ermöglicht den Aufruf als Funktion: `useCase(track)` */
    suspend operator fun invoke(track: SubtitleTrackInfo?) = execute(track)
}

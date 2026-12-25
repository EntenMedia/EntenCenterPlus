package de.entencenter.core.domain.usecase

import de.entencenter.core.player.VideoRotationHelper
import de.entencenter.core.service.PlayerConnection

/**
 * Dreht die Videoausgabe im internen Media3-Player um 0, 90, 180 oder 270 Grad.
 *
 * Die Rotation wird über den [VideoRotationHelper] auf die aktuelle Player-Verbindung
 * angewendet. Der UseCase validiert den übergebenen Grad-Wert und lehnt ungültige
 * Werte mit einer [IllegalArgumentException] ab.
 */
class RotateVideoUseCase(
    private val playerConnection: PlayerConnection,
    private val videoRotationHelper: VideoRotationHelper
) {

    /**
     * Führt die Rotation aus.
     *
     * @param degrees Rotationsgrad im Uhrzeigersinn. Erlaubt: 0, 90, 180, 270.
     * @throws IllegalArgumentException wenn [degrees] nicht 0, 90, 180 oder 270 ist.
     */
    fun execute(degrees: Int) {
        val validDegrees = validateDegrees(degrees)
        videoRotationHelper.applyRotation(playerConnection, validDegrees)
    }

    private fun validateDegrees(degrees: Int): Int {
        return when (degrees) {
            0, 90, 180, 270 -> degrees
            else -> throw IllegalArgumentException(
                "Ungültige Rotationsgrad: $degrees. Erlaubt sind 0, 90, 180 und 270 Grad."
            )
        }
    }
}

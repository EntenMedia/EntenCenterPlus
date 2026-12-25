package de.entencenter.core.domain.usecase

import de.entencenter.core.data.repository.PlayerRepository

class SetPlaybackSpeedUseCase(
    private val playerRepository: PlayerRepository
) {

    companion object {
        const val MIN_SPEED = 0.5f
        const val MAX_SPEED = 2.0f
        const val DEFAULT_SPEED = 1.0f
    }

    /**
     * Setzt die Wiedergabegeschwindigkeit.
     *
     * @param speed gewünschte Geschwindigkeit (z. B. 0.5f bis 2.0f).
     *              Der Wert wird auf den gültigen Bereich [MIN_SPEED] bis [MAX_SPEED] begrenzt.
     */
    suspend fun execute(speed: Float) {
        val clampedSpeed = speed.coerceIn(MIN_SPEED, MAX_SPEED)
        playerRepository.setPlaybackSpeed(clampedSpeed)
    }

    /**
     * Gibt die aktuell eingestellte Wiedergabegeschwindigkeit zurück.
     */
    suspend fun getCurrentSpeed(): Float {
        return playerRepository.getPlaybackSpeed()
    }
}

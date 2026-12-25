package de.entencenter.core.domain.usecase

import de.entencenter.core.data.repository.PlayerRepository
import javax.inject.Inject

class StopMediaUseCase @Inject constructor(
    private val playerRepository: PlayerRepository
) {

    suspend fun execute() {
        playerRepository.stopPlayback()
    }
}

package de.entencenter.core.domain.usecase

import de.entencenter.core.data.livetv.repository.LiveTvRepository
import javax.inject.Inject

class RemoveCustomPlaylistUseCase @Inject constructor(
    private val liveTvRepository: LiveTvRepository
) {

    suspend fun invoke(playlistId: String): Boolean {
        return liveTvRepository.removeCustomPlaylist(playlistId)
    }
}

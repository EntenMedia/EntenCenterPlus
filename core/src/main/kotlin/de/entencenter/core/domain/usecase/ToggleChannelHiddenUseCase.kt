package de.entencenter.core.domain.usecase

import de.entencenter.core.data.livetv.repository.LiveTvRepository
import javax.inject.Inject

/**
 * UseCase zum Ausblenden oder Einblenden von Sendern in der Senderübersicht.
 *
 * Toggelt den `isHidden`-Status eines Kanals über das [LiveTvRepository] und
 * gibt den neuen Status zurück (`true` = ausgeblendet, `false` = sichtbar).
 */
class ToggleChannelHiddenUseCase @Inject constructor(
    private val liveTvRepository: LiveTvRepository
) {

    /**
     * Blendet den Sender mit der angegebenen [channelId] aus oder blendet ihn wieder ein.
     *
     * @return der neue Hidden-Status nach dem Toggle
     */
    suspend fun invoke(channelId: String): Boolean {
        return liveTvRepository.toggleChannelHidden(channelId)
    }
}

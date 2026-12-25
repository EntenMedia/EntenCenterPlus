package de.entencenter.core.domain.usecase

import javax.inject.Inject

import de.entencenter.core.data.livetv.repository.LiveTvRepository

/**
 * UseCase zur dauerhaften Neusortierung von Sendern.
 *
 * Wird sowohl vom Touch-Drag-and-Drop (Handy/Tablet) als auch vom D-Pad-
 * Verschieben-Modus (Android TV) verwendet. Die übergebene Liste definiert
 * die neue, persistente Reihenfolge aller beteiligten Kanal-IDs.
 */
class ReorderChannelsUseCase @Inject constructor(
    private val liveTvRepository: LiveTvRepository
) {

    /**
     * Speichert die übergebene Kanal-Reihenfolge dauerhaft.
     *
     * @param channelIds Kanal-IDs in der gewünschten Reihenfolge.
     *                   Duplikate werden entfernt, leere oder null-IDs ignoriert.
     * @throws IllegalArgumentException wenn [channelIds] null ist.
     */
    suspend operator fun invoke(channelIds: List<String>) {
        if (channelIds == null) {
            throw IllegalArgumentException("channelIds darf nicht null sein")
        }

        val orderedIds = channelIds
            .filter { it.isNotBlank() }
            .distinct()

        liveTvRepository.reorderChannels(orderedIds)
    }
}

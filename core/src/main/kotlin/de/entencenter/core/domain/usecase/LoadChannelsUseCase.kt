package de.entencenter.core.domain.usecase

import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.repository.LiveTvRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * UseCase zum Laden und Filtern von Live-TV-Kanälen.
 *
 * Filterkriterien:
 * - Anbieter (providerId)
 * - Gruppe (group)
 * - Sichtbarkeit (ausgeblendete Kanäle ein- oder ausschließen)
 *
 * Das Ergebnis ist standardmäßig nach der gespeicherten Sortierposition aufsteigend sortiert.
 */
class LoadChannelsUseCase @Inject constructor(
    private val liveTvRepository: LiveTvRepository
) {

    /**
     * Filter für die Kanalauswahl.
     *
     * @param providerId wenn gesetzt, werden nur Kanäle dieses Anbieters geladen (null = alle Anbieter)
     * @param group wenn gesetzt, werden nur Kanäle dieser Gruppe geladen (null = alle Gruppen)
     * @param includeHidden wenn false (Standard), werden ausgeblendete Kanäle ausgeschlossen
     * @param sortByPosition wenn true (Standard), wird das Ergebnis nach [Channel.sortPosition] sortiert
     */
    data class ChannelFilter(
        val providerId: String? = null,
        val group: String? = null,
        val includeHidden: Boolean = false,
        val sortByPosition: Boolean = true
    )

    /**
     * Liefert einen beobachtbaren Strom von Kanälen gemäß dem angegebenen Filter.
     */
    operator fun invoke(filter: ChannelFilter = ChannelFilter()): Flow<List<Channel>> {
        return liveTvRepository.getChannels()
            .map { channels ->
                channels.filter { channel ->
                    val matchesProvider = filter.providerId == null || channel.providerId == filter.providerId
                    val matchesGroup = filter.group == null || channel.group == filter.group
                    val matchesVisibility = filter.includeHidden || !channel.isHidden
                    matchesProvider && matchesGroup && matchesVisibility
                }.let { filtered ->
                    if (filter.sortByPosition) filtered.sortedBy { it.sortPosition } else filtered
                }
            }
    }

    /**
     * Liefert einen beobachtbaren Strom aller sichtbaren Kanäle eines bestimmten Anbieters.
     */
    fun forProvider(providerId: String): Flow<List<Channel>> {
        return invoke(ChannelFilter(providerId = providerId, includeHidden = false))
    }

    /**
     * Liefert einen beobachtbaren Strom aller sichtbaren Kanäle einer bestimmten Gruppe.
     */
    fun forGroup(group: String): Flow<List<Channel>> {
        return invoke(ChannelFilter(group = group, includeHidden = false))
    }
}

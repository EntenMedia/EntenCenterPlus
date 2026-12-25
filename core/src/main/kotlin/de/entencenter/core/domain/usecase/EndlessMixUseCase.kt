package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.CachedMediaItem
import de.entencenter.core.data.model.WatchlistEntry
import de.entencenter.core.data.repository.CachedMediaRepository
import de.entencenter.core.data.repository.PlayQueueRepository
import de.entencenter.core.data.repository.WatchlistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class EndlessMixUseCase(
    private val playQueueRepository: PlayQueueRepository,
    private val watchlistRepository: WatchlistRepository,
    private val cachedMediaRepository: CachedMediaRepository,
) {

    enum class MixSource {
        QUEUE,
        WATCHLIST
    }

    data class MixResult(
        val items: List<CachedMediaItem>,
        val source: MixSource,
        val shuffle: Boolean,
        val totalSourceItems: Int
    )

    suspend fun execute(
        source: MixSource,
        profileId: String,
        nasId: String,
        shuffle: Boolean = true,
        maxItems: Int = 1000
    ): MixResult {
        return withContext(Dispatchers.Default) {
            val mediaIds = when (source) {
                MixSource.QUEUE -> playQueueRepository.loadQueueForProfile(profileId, nasId)
                    .mapNotNull { it.mediaItemId }
                MixSource.WATCHLIST -> watchlistRepository.loadWatchlistForProfile(profileId, nasId)
                    .mapNotNull { it.mediaId }
            }.distinct()

            val totalSourceItems = mediaIds.size

            val playbackItems = mediaIds
                .mapNotNull { mediaId -> cachedMediaRepository.getPlaybackItem(mediaId) }

            val mixed = if (shuffle && playbackItems.isNotEmpty()) {
                playbackItems.shuffled()
            } else {
                playbackItems
            }

            val endless = if (mixed.isEmpty() || maxItems <= 0) {
                emptyList()
            } else {
                generateSequence(mixed) { mixed }
                    .flatten()
                    .take(maxItems.coerceAtLeast(1))
                    .toList()
            }

            MixResult(
                items = endless,
                source = source,
                shuffle = shuffle,
                totalSourceItems = totalSourceItems
            )
        }
    }
}

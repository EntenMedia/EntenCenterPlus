package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.WatchlistItem
import de.entencenter.core.data.repository.WatchlistRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/**
 * UseCase zum Hinzufügen und Entfernen von Medien auf der Watchlist eines Profils.
 *
 * Alle Änderungen werden über das [WatchlistRepository] persistiert und sind damit
 * geräteübergreifend über das NAS synchronisiert.
 */
class AddToWatchlistUseCase @Inject constructor(
    private val repository: WatchlistRepository
) {

    /** Fügt ein Element zur Watchlist hinzu oder aktualisiert es, falls es bereits existiert. */
    suspend fun add(item: WatchlistItem) {
        repository.add(item)
    }

    /** Entfernt ein Element anhand seiner Watchlist-ID. */
    suspend fun remove(itemId: String) {
        repository.remove(itemId)
    }

    /** Entfernt ein Element anhand von Profil-ID und Medien-ID. */
    suspend fun removeByMediaItem(profileId: String, mediaItemId: String) {
        repository.removeByMediaItem(profileId, mediaItemId)
    }

    /** Schaltet ein Element auf der Watchlist um (hinzufügen/entfernen). */
    suspend fun toggle(item: WatchlistItem) {
        if (repository.contains(item.profileId, item.mediaItemId)) {
            repository.removeByMediaItem(item.profileId, item.mediaItemId)
        } else {
            repository.add(item)
        }
    }

    /** Gibt die komplette Watchlist eines Profils als Fluss zurück. */
    fun watchlist(profileId: String): Flow<List<WatchlistItem>> {
        return repository.getWatchlist(profileId)
    }

    /** Gibt zurück, ob ein Medium bereits auf der Watchlist des Profils steht. */
    fun isOnWatchlist(profileId: String, mediaItemId: String): Flow<Boolean> {
        return repository.isOnWatchlist(profileId, mediaItemId)
    }

    /** Prüft einmalig (suspend), ob ein Medium auf der Watchlist steht. */
    suspend fun contains(profileId: String, mediaItemId: String): Boolean {
        return repository.contains(profileId, mediaItemId)
    }
}

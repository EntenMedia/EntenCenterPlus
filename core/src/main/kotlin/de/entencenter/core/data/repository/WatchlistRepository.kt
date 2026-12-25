package de.entencenter.core.data.repository

import de.entencenter.core.data.model.WatchlistItem
import kotlinx.coroutines.flow.Flow

interface WatchlistRepository {

    /**
     * Fügt einen Eintrag zur Watchlist hinzu oder aktualisiert ihn, falls er bereits existiert.
     *
     * @param item der zu speichernde Watchlist-Eintrag
     * @return die generierte Datenbank-ID des Eintrags
     */
    suspend fun addToWatchlist(item: WatchlistItem): Long

    /**
     * Entfernt einen Eintrag aus der Watchlist anhand seiner internen ID.
     *
     * @param watchlistId die ID des Watchlist-Eintrags
     * @return die Anzahl der gelöschten Zeilen
     */
    suspend fun removeFromWatchlist(watchlistId: Long): Int

    /**
     * Entfernt einen Eintrag aus der Watchlist anhand von Benutzer-ID und Medien-ID.
     *
     * @param userId die ID des Benutzerprofils
     * @param mediaId die ID des Mediums
     * @return die Anzahl der gelöschten Zeilen
     */
    suspend fun removeFromWatchlistByMedia(userId: String, mediaId: String): Int

    /**
     * Prüft, ob ein Medium für den angegebenen Benutzer auf der Watchlist steht.
     *
     * @param userId die ID des Benutzerprofils
     * @param mediaId die ID des Mediums
     * @return true, wenn das Medium auf der Watchlist steht
     */
    suspend fun isWatchlisted(userId: String, mediaId: String): Boolean

    /**
     * Gibt alle Watchlist-Einträge eines Benutzers als beobachtbaren Fluss zurück.
     *
     * @param userId die ID des Benutzerprofils
     * @return Fluss mit der aktuellen Liste der Watchlist-Einträge
     */
    fun getWatchlist(userId: String): Flow<List<WatchlistItem>>

    /**
     * Gibt alle Watchlist-Einträge eines Benutzers einmalig zurück.
     *
     * @param userId die ID des Benutzerprofils
     * @return Liste der Watchlist-Einträge
     */
    suspend fun getWatchlistItems(userId: String): List<WatchlistItem>

    /**
     * Löscht alle Watchlist-Einträge eines Benutzers.
     *
     * @param userId die ID des Benutzerprofils
     * @return die Anzahl der gelöschten Zeilen
     */
    suspend fun clearWatchlist(userId: String): Int

    /**
     * Gibt die Anzahl der Watchlist-Einträge eines Benutzers zurück.
     *
     * @param userId die ID des Benutzerprofils
     * @return Anzahl der Einträge
     */
    suspend fun getWatchlistCount(userId: String): Int
}

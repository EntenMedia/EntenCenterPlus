package de.entencenter.core.data.repository

import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.Genre
import de.entencenter.core.data.model.HiddenTitle
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.data.model.Trailer
import de.entencenter.core.data.model.UserProfile
import de.entencenter.core.data.model.WatchlistItem
import kotlinx.coroutines.flow.Flow

/**
 * Interface für den Zugriff auf die persönliche Mediathek.
 *
 * Alle Lesevorgänge liefern [Flow], damit die Oberfläche reaktiv auf Änderungen
 * reagieren kann. Schreibvorgänge sind suspend-Funktionen und geben zurück,
 * ob die Operation erfolgreich war.
 */
interface MediaLibraryRepository {

    /**
     * Gibt alle Medienartikel der angegebenen [category] für das [profile] zurück.
     * Die Liste berücksichtigt die FSK-Altersfreigabe des Profils sowie ausgeblendete Titel.
     */
    fun getMediaItems(category: MediaCategory, profile: UserProfile): Flow<List<MediaItem>>

    /**
     * Gibt den Medienartikel mit der angegebenen [id] zurück oder null, falls nicht vorhanden.
     */
    suspend fun getMediaItemById(id: String): MediaItem?

    /**
     * Sucht über alle Rubriken hinweg nach Medien, die [query] im Titel oder in den Metadaten enthalten.
     * Das Ergebnis wird als [SearchResult] zurückgegeben.
     */
    fun searchMedia(query: String, profile: UserProfile): Flow<SearchResult>

    /**
     * Filtert die Mediathek nach den angegebenen [criteria] (Genre, Anfangsbuchstabe, usw.)
     * für das [profile].
     */
    fun filterMedia(criteria: FilterCriteria, profile: UserProfile): Flow<List<MediaItem>>

    /**
     * Sortiert eine vorhandene [items]-Liste gemäß den [criteria] und gibt die sortierte Liste zurück.
     */
    suspend fun sortMedia(items: List<MediaItem>, criteria: FilterCriteria): List<MediaItem>

    /**
     * Markiert den Medienartikel mit [itemId] als gesehen ([seen] = true) oder ungesehen.
     */
    suspend fun markSeen(itemId: String, seen: Boolean): Boolean

    /**
     * Bewertet den Medienartikel mit [itemId] mit [rating] Sternen (0.5-Schritte, 0.0 bis 5.0).
     * Eine Bewertung ist erst nach dem Ansehen sinnvoll.
     */
    suspend fun rateMedia(itemId: String, rating: Float): Boolean

    /**
     * Fügt den Medienartikel mit [itemId] zur Watchlist hinzu oder entfernt ihn davon.
     * Gibt zurück, ob der Artikel danach auf der Watchlist steht.
     */
    suspend fun toggleWatchlist(itemId: String): Boolean

    /**
     * Gibt zurück, ob der Medienartikel mit [itemId] auf der Watchlist des aktuellen Profils steht.
     */
    suspend fun isWatchlisted(itemId: String): Boolean

    /**
     * Blendet den Medienartikel mit [itemId] aus der eigenen Ansicht aus ([hidden] = true)
     * oder blendet ihn wieder ein.
     */
    suspend fun hideTitle(itemId: String, hidden: Boolean): Boolean

    /**
     * Aktualisiert oder erstellt den [entry] für die Weiterschauen-Liste.
     */
    suspend fun updateContinueWatching(entry: ContinueWatchingEntry): Boolean

    /**
     * Gibt die Watchlist des [profile] als [Flow] zurück.
     */
    fun getWatchlist(profile: UserProfile): Flow<List<WatchlistItem>>

    /**
     * Gibt die ausgeblendeten Titel des [profile] als [Flow] zurück.
     */
    fun getHiddenTitles(profile: UserProfile): Flow<List<HiddenTitle>>

    /**
     * Gibt die Weiterschauen-Einträge des [profile] als [Flow] zurück.
     */
    fun getContinueWatching(profile: UserProfile): Flow<List<ContinueWatchingEntry>>

    /**
     * Gibt die zwischengespeicherten Metadaten für den Medienartikel mit [itemId] zurück.
     */
    suspend fun getMediaMetadata(itemId: String): MediaMetadata?

    /**
     * Speichert [metadata] für einen Medienartikel im lokalen Cache.
     */
    suspend fun saveMediaMetadata(metadata: MediaMetadata): Boolean

    /**
     * Gibt den offiziellen Trailer für den Medienartikel mit [itemId] zurück.
     */
    suspend fun getTrailer(itemId: String): Trailer?

    /**
     * Gibt alle verfügbaren [Genre] für die angegebene [category] zurück.
     */
    fun getGenres(category: MediaCategory): Flow<List<Genre>>

    /**
     * Synchronisiert die lokale Mediathek mit dem NAS und gibt zurück, ob die Synchronisation erfolgreich war.
     */
    suspend fun syncWithNas(): Boolean
}

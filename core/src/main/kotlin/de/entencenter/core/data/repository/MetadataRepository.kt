package de.entencenter.core.data.repository

import de.entencenter.core.data.model.Genre
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.data.model.Trailer
import kotlinx.coroutines.flow.Flow

/**
 * Interface für den Abruf und die Verwaltung von Medien-Metadaten.
 *
 * Die Implementierung kapselt den Zugriff auf externe Metadaten-Quellen (TMDB, iTunes DE,
 * TVMaze, Wikipedia DE) sowie den lokalen Room-Cache. Alle netzwerkabhängigen Operationen
 * sind suspend-Funktionen und müssen aus einer Kotlin-Coroutine aufgerufen werden.
 */
interface MetadataRepository {

    /**
     * Gibt die Metadaten für das angegebene [mediaItem] zurück.
     *
     * Zuerst wird der lokale Cache konsultiert. Liefert dieser keine aktuellen Daten,
     * erfolgt ein Abruf über die registrierten Metadaten-Clients. Gibt es keine
     * passenden Metadaten, wird null zurückgegeben.
     */
    suspend fun getMetadata(mediaItem: MediaItem): MediaMetadata?

    /**
     * Beobachtet die Metadaten für [mediaItem] als Fluss.
     *
     * Emittiert zunächst den Cache-Inhalt und anschließend aktualisierte Werte,
     * sobald ein Netzwerk-Abruf abgeschlossen ist.
     */
    fun observeMetadata(mediaItem: MediaItem): Flow<MediaMetadata?>

    /**
     * Sucht über alle konfigurierten Metadaten-Quellen nach [query].
     *
     * @param category optionaler Filter auf eine Mediathek-Rubrik
     * @param limit maximale Anzahl der zurückgegebenen Ergebnisse
     */
    suspend fun searchMetadata(
        query: String,
        category: MediaCategory? = null,
        limit: Int = 25
    ): List<SearchResult>

    /**
     * Gibt den offiziellen Trailer für [mediaItem] zurück, sofern verfügbar.
     */
    suspend fun getTrailer(mediaItem: MediaItem): Trailer?

    /**
     * Aktualisiert die Metadaten für [mediaItem] erzwungenermaßen aus dem Netzwerk
     * und schreibt das Ergebnis in den lokalen Cache.
     */
    suspend fun refreshMetadata(mediaItem: MediaItem): MediaMetadata?

    /**
     * Gibt alle verfügbaren Genres für die angegebene [category] zurück.
     */
    suspend fun getGenres(category: MediaCategory): List<Genre>

    /**
     * Speichert [metadata] im lokalen Cache.
     */
    suspend fun cacheMetadata(metadata: MediaMetadata)

    /**
     * Entfernt die zwischengespeicherten Metadaten für die angegebene Medien-ID.
     */
    suspend fun evictMetadata(mediaItemId: String)
}

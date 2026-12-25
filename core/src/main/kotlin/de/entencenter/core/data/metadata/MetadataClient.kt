package de.entencenter.core.data.metadata

import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.Trailer
import kotlin.Result

/**
 * Schnittstelle für alle Metadaten-Clients (TMDB, iTunes, TVMaze, Wikipedia, Trailer).
 *
 * Jeder Client liefert Metadaten in einem einheitlichen [MediaMetadata]-Format,
 * sodass die App unabhängig von der konkreten Quelle arbeitet.
 */
interface MetadataClient {

    /** Eindeutige Kennung der Metadatenquelle (z. B. "tmdb", "itunes", "tvmaze", "wikipedia"). */
    val sourceId: String

    /** Anzeigename der Quelle für die Benutzeroberfläche. */
    val sourceName: String

    /** Gibt an, ob dieser Client offizielle Trailer liefern kann. */
    val supportsTrailers: Boolean

    /**
     * Sucht nach Medien anhand einer Suchanfrage.
     *
     * @param query Suchbegriff
     * @param mediaType optionaler Filter nach Medientyp
     * @param limit maximale Anzahl Ergebnisse (Standard: 20)
     * @return Liste von [MediaMetadata]-Objekten bei Erfolg, sonst Exception
     */
    suspend fun search(
        query: String,
        mediaType: MediaItem.MediaType? = null,
        limit: Int = 20
    ): Result<List<MediaMetadata>>

    /**
     * Ruft detaillierte Metadaten zu einer externen ID ab.
     *
     * @param externalId ID der externen Quelle
     * @param mediaType Medientyp
     * @return [MediaMetadata] oder null, wenn nicht gefunden
     */
    suspend fun getDetails(
        externalId: String,
        mediaType: MediaItem.MediaType
    ): Result<MediaMetadata?>

    /**
     * Ruft offizielle Trailer zu einem Medium ab.
     *
     * @param externalId ID der externen Quelle
     * @param mediaType Medientyp
     * @return Liste von [Trailer]-Objekten
     */
    suspend fun getTrailers(
        externalId: String,
        mediaType: MediaItem.MediaType
    ): Result<List<Trailer>>

    /**
     * Prüft, ob der Client aktuell erreichbar und konfiguriert ist (z. B. API-Key vorhanden).
     *
     * @return true bei Erfolg, sonst Exception
     */
    suspend fun isAvailable(): Result<Boolean>
}

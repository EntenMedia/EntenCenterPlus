package de.entencenter.core.data.metadata

import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.MediaType
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.data.model.Trailer
import javax.inject.Inject
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlin.Retention
import kotlin.annotation.AnnotationRetention.BINARY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Qualifier
@Retention(BINARY)
annotation class TmdbMetadataClient

@Qualifier
@Retention(BINARY)
annotation class ItunesMetadataClient

@Qualifier
@Retention(BINARY)
annotation class TvmazeMetadataClient

@Qualifier
@Retention(BINARY)
annotation class WikipediaMetadataClient

/**
 * Aggregiert Metadaten aus mehreren Quellen (TMDB, iTunes, TVMaze, Wikipedia).
 *
 * Die Quellen werden in einer festen Priorität abgefragt. Fehlende Felder werden
 * von nachgelagerten Quellen ergänzt, ohne bereits vorhandene Werte zu überschreiben.
 * Fehler bei einer einzelnen Quelle führen nicht zum Abbruch des gesamten Vorgangs.
 */
@Singleton
class MetadataAggregator @Inject constructor(
    @TmdbMetadataClient private val tmdbClient: MetadataClient,
    @ItunesMetadataClient private val itunesClient: MetadataClient,
    @TvmazeMetadataClient private val tvmazeClient: MetadataClient,
    @WikipediaMetadataClient private val wikipediaClient: MetadataClient,
    private val trailerClient: TrailerClient
) {

    private val clients: List<MetadataClient>
        get() = listOf(tmdbClient, itunesClient, tvmazeClient, wikipediaClient)

    /**
     * Sucht nach Medien über alle konfigurierten Quellen und aggregiert die Ergebnisse.
     * Duplikate (gleiche externe ID und Quelle) werden entfernt.
     */
    suspend fun searchAll(
        query: String,
        mediaType: MediaType? = null
    ): List<SearchResult> = withContext(Dispatchers.Default) {
        val results = mutableListOf<SearchResult>()
        val seenIds = mutableSetOf<String>()

        for (client in clients) {
            try {
                val clientResults = client.search(query, mediaType).getOrElse { emptyList() }
                for (metadata in clientResults) {
                    val key = "${client.sourceName}:${metadata.externalId}"
                    if (seenIds.add(key)) {
                        results.add(
                            SearchResult(
                                externalId = metadata.externalId,
                                source = client.sourceName,
                                title = metadata.title,
                                mediaType = mediaType ?: MediaType.OTHER,
                                relevanceScore = metadata.popularity?.let { it.toDouble() } ?: 0.0
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Einzelne Quelle fehlgeschlagen – mit nächsten fortfahren
                continue
            }
        }

        results.sortedByDescending { it.relevanceScore }
    }

    /**
     * Ruft detaillierte Metadaten für ein Suchergebnis ab und ergänzt sie
     * schrittweise aus weiteren Quellen.
     */
    suspend fun getMetadata(searchResult: SearchResult): MediaMetadata? = withContext(Dispatchers.Default) {
        // Primärquelle: die Quelle, aus der das Suchergebnis stammt
        val primary = findClientBySource(searchResult.source)
        var metadata: MediaMetadata? = null

        if (primary != null) {
            try {
                metadata = primary.getDetails(searchResult.externalId, searchResult.mediaType).getOrElse { null }
            } catch (e: Exception) {
                metadata = null
            }
        }

        // Fallback: andere Quellen, falls primär keine Daten lieferte
        if (metadata == null) {
            for (client in clients) {
                if (client === primary) continue
                try {
                    val candidate = client.getDetails(searchResult.externalId, searchResult.mediaType).getOrElse { null }
                    if (candidate != null) {
                        metadata = candidate
                        break
                    }
                } catch (e: Exception) {
                    continue
                }
            }
        }

        if (metadata == null) return@withContext null

        // Fehlende Felder aus weiteren Quellen ergänzen (ohne Überschreibung)
        for (client in clients) {
            if (client === primary) continue
            try {
                val additional = client.getDetails(searchResult.externalId, searchResult.mediaType).getOrElse { null }
                if (additional != null) {
                    metadata = mergeMetadata(metadata, additional)
                }
            } catch (e: Exception) {
                continue
            }
        }

        // Trailer anreichern
        try {
            val trailers = trailerClient.getTrailers(searchResult.externalId, searchResult.mediaType).getOrElse { emptyList() }
            metadata = metadata.copy(trailers = trailers)
        } catch (e: Exception) {
            // Trailer sind optional
        }

        metadata
    }

    private fun findClientBySource(source: String): MetadataClient? =
        clients.firstOrNull { it.sourceName.equals(source, ignoreCase = true) }

    private fun mergeMetadata(primary: MediaMetadata, additional: MediaMetadata): MediaMetadata =
        primary.copy(
            overview = primary.overview.takeIf { it.isNotBlank() } ?: additional.overview,
            posterPath = primary.posterPath.takeIf { it.isNotBlank() } ?: additional.posterPath,
            backdropPath = primary.backdropPath.takeIf { it.isNotBlank() } ?: additional.backdropPath,
            releaseDateEpochMs = primary.releaseDateEpochMs ?: additional.releaseDateEpochMs,
            durationMinutes = primary.durationMinutes ?: additional.durationMinutes,
            rating = primary.rating ?: additional.rating,
            genres = primary.genres.takeIf { it.isNotEmpty() } ?: additional.genres,
            trailers = primary.trailers.takeIf { it.isNotEmpty() } ?: additional.trailers
        )
}

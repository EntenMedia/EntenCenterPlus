package de.entencenter.core.data.metadata

import android.content.Context
import androidx.media3.common.MediaItem
import dagger.hilt.android.qualifiers.ApplicationContext
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.Trailer
import io.ktor.client.*
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.contentnegotiation.json
import io.ktor.client.plugins.httptimeout.HttpTimeout
import io.ktor.client.request.*
import io.ktor.http.URLProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.*
import kotlinx.serialization.json.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ItunesClient @Inject constructor(
    @ApplicationContext private val context: Context
) : MetadataClient {

    override val sourceId: String = "itunes_de"
    override val sourceName: String = "iTunes DE"
    override val supportsTrailers: Boolean = false

    private val client = HttpClient(Android(context)) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true; explicitNulls = false })
        }
        install(HttpTimeout) {
            connectTimeout = 10_000
            socketTimeout = 15_000
        }
        defaultRequest {
            header("Accept", "application/json")
            header("Accept-Language", "de-DE")
        }
    }

    override suspend fun isAvailable(): Boolean = withContext(Dispatchers.Default) {
        try {
            client.get<ItunesSearchResponse> {
                url {
                    protocol = URLProtocol.HTTPS
                    host = "itunes.apple.com"
                    path = "/search"
                    parameter("term", "test")
                    parameter("country", "DE")
                    parameter("lang", "de_DE")
                    parameter("limit", "1")
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun search(
        query: String,
        mediaType: MediaItem.MediaType?,
        limit: Int = 25
    ): Result<List<MediaMetadata>> = withContext(Dispatchers.Default) {
        try {
            val response = client.get<ItunesSearchResponse> {
                url {
                    protocol = URLProtocol.HTTPS
                    host = "itunes.apple.com"
                    path = "/search"
                    parameter("term", query)
                    parameter("country", "DE")
                    parameter("lang", "de_DE")
                    parameter("limit", limit.toString())
                    mediaType?.let { parameter("media", mediaTypeToItunes(it)) }
                }
            }
            Result.success(response.results.map { it.toMediaMetadata() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDetails(
        externalId: String,
        mediaType: MediaItem.MediaType?
    ): Result<MediaMetadata?> = withContext(Dispatchers.Default) {
        try {
            val response = client.get<ItunesSearchResponse> {
                url {
                    protocol = URLProtocol.HTTPS
                    host = "itunes.apple.com"
                    path = "/lookup"
                    parameter("id", externalId)
                    parameter("country", "DE")
                    parameter("lang", "de_DE")
                }
            }
            Result.success(response.results.firstOrNull()?.toMediaMetadata())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getTrailers(
        externalId: String,
        mediaType: MediaItem.MediaType?
    ): Result<List<Trailer>> = withContext(Dispatchers.Default) {
        Result.success(emptyList())
    }

    private fun mediaTypeToItunes(type: MediaItem.MediaType): String = when (type) {
        MediaItem.MediaType.VIDEO -> "movie"
        MediaItem.MediaType.AUDIO -> "music"
        MediaItem.MediaType.IMAGE -> "all"
        MediaItem.MediaType.TEXT -> "all"
        MediaItem.MediaType.APPLICATION -> "software"
        MediaItem.MediaType.UNKNOWN -> "all"
    }

    private fun ItunesResult.toMediaMetadata(): MediaMetadata {
        val releaseDateMs = releaseDate?.let { parseItunesDate(it) } ?: 0L
        val artworkUrl = artworkUrl100?.replace("100x100bb.jpg", "500x500bb.jpg")

        return MediaMetadata(
            externalId = (trackId ?: collectionId)?.toString(),
            externalSource = sourceId,
            title = trackName ?: collectionName ?: "Unbekannter Titel",
            originalTitle = null,
            overview = longDescription ?: shortDescription,
            posterPath = artworkUrl,
            backdropPath = null,
            genres = primaryGenreName?.let { listOf(it) } ?: emptyList(),
            studios = emptyList(),
            releaseDateEpochMs = releaseDateMs.takeIf { it > 0 },
            rating = null,
            durationMinutes = trackTimeMillis?.let { (it / 60_000).toInt() }
                ?: collectionTimeMillis?.let { (it / 60_000).toInt() },
            externalUrl = trackViewUrl ?: collectionViewUrl,
            trailerUrl = previewUrl,
            subtitleUrls = emptyList(),
            chapterList = emptyList(),
            bookmarks = emptyList()
        )
    }

    private fun parseItunesDate(dateString: String): Long? {
        return try {
            val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.ROOT)
            format.timeZone = java.util.TimeZone.getTimeZone("UTC")
            format.parse(dateString)?.time
        } catch (e: Exception) {
            null
        }
    }

    @Serializable
    private data class ItunesSearchResponse(
        val resultCount: Int,
        @SerialName("results") val results: List<ItunesResult>
    )

    @Serializable
    private data class ItunesResult(
        val wrapperType: String? = null,
        val kind: String? = null,
        val collectionId: Long? = null,
        val trackId: Long? = null,
        val artistName: String? = null,
        val collectionName: String? = null,
        val trackName: String? = null,
        val collectionCensoredName: String? = null,
        val trackCensoredName: String? = null,
        val collectionViewUrl: String? = null,
        val feedUrl: String? = null,
        val trackViewUrl: String? = null,
        val artworkUrl30: String? = null,
        val artworkUrl60: String? = null,
        val artworkUrl100: String? = null,
        val collectionPrice: Double? = null,
        val trackPrice: Double? = null,
        val releaseDate: String? = null,
        val collectionExplicitness: String? = null,
        val trackExplicitness: String? = null,
        val discCount: Int? = null,
        val discNumber: Int? = null,
        val trackCount: Int? = null,
        val trackNumber: Int? = null,
        val trackTimeMillis: Long? = null,
        val country: String? = null,
        val currency: String? = null,
        val primaryGenreName: String? = null,
        val contentAdvisoryRating: String? = null,
        val shortDescription: String? = null,
        val longDescription: String? = null,
        val previewUrl: String? = null
    )
}

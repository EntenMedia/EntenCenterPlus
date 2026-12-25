package de.entencenter.core.data.metadata

import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.Trailer
import io.ktor.client.*
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

class TvmazeClient @Inject constructor(
    private val httpClient: HttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
) : MetadataClient {

    override val sourceId: String = "tvmaze"
    override val sourceName: String = "tvmaze"
    override val supportsTrailers: Boolean = false

    private val baseUrl = "https://api.tvmaze.com"

    private val dateFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.GERMANY).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    override suspend fun search(query: String, mediaType: MediaItem.MediaType?, limit: Int): Result<List<MediaMetadata>> {
        return withContext(Dispatchers.Default) {
            if (query.isBlank()) {
                Result.success(emptyList())
            } else {
                runCatching {
                    val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
                    val response = httpClient.get("$baseUrl/search/shows?q=$encoded")
                    when (response.status) {
                        HttpStatusCode.OK -> {
                            val element = json.decodeFromString<JsonElement>(response.bodyAsText())
                            mapSearchResults(element).take(limit)
                        }
                        else -> emptyList()
                    }
                }
            }
        }
    }

    override suspend fun getDetails(externalId: String, mediaType: MediaItem.MediaType): Result<MediaMetadata?> {
        return withContext(Dispatchers.Default) {
            if (externalId.isBlank()) {
                Result.success(null)
            } else {
                runCatching {
                    val response = httpClient.get("$baseUrl/shows/$externalId")
                    when (response.status) {
                        HttpStatusCode.OK -> {
                            val element = json.decodeFromString<JsonElement>(response.bodyAsText())
                            if (element is JsonObject) {
                                mapShowToMetadata(element)
                            } else {
                                null
                            }
                        }
                        else -> null
                    }
                }
            }
        }
    }

    override suspend fun getTrailers(externalId: String, mediaType: MediaItem.MediaType): Result<List<Trailer>> {
        return Result.success(emptyList())
    }

    override suspend fun isAvailable(): Result<Boolean> {
        return withContext(Dispatchers.Default) {
            runCatching {
                val response = httpClient.head("$baseUrl")
                response.status.isSuccess()
            }
        }
    }

    suspend fun getEpisodes(showId: String): List<MediaMetadata> {
        return withContext(Dispatchers.Default) {
            if (showId.isBlank()) {
                emptyList()
            } else {
                val response = httpClient.get("$baseUrl/shows/$showId/episodes")
                when (response.status) {
                    HttpStatusCode.OK -> {
                        val element = json.decodeFromString<JsonElement>(response.bodyAsText())
                        if (element is JsonArray) {
                            element.mapNotNull { it as? JsonObject }.mapNotNull { mapEpisodeToMetadata(it, showId) }
                        } else {
                            emptyList()
                        }
                    }
                    else -> emptyList()
                }
            }
        }
    }

    private fun mapSearchResults(element: JsonElement): List<MediaMetadata> {
        return if (element is JsonArray) {
            element.mapNotNull { it as? JsonObject }
                .mapNotNull { obj ->
                    val show = obj["show"] as? JsonObject
                    show?.let { mapShowToMetadata(it) }
                }
        } else {
            emptyList()
        }
    }

    private fun mapShowToMetadata(show: JsonObject): MediaMetadata? {
        val id = show["id"]?.jsonPrimitive?.content?.toString() ?: return null
        val name = show["name"]?.jsonPrimitive?.content?.toString() ?: return null
        val rawSummary = show["summary"]?.jsonPrimitive?.content?.toString()
        val summary = rawSummary?.removeSurrounding("<p>", "</p>")?.replace(Regex("<br */?>"), "\n")?.replace(Regex("<[^>]*>"), "")?.trim()
        val genresArray = show["genres"] as? JsonArray
        val genres = genresArray?.mapNotNull { it.jsonPrimitive?.content?.toString()?.takeIf { it.isNotBlank() } } ?: emptyList()
        val ratingObject = show["rating"] as? JsonObject
        val averageRating = ratingObject?["average"]?.jsonPrimitive?.content?.toString()?.toDoubleOrNull()
        val imageObject = show["image"] as? JsonObject
        val posterPath = imageObject?["medium"]?.jsonPrimitive?.content?.toString()
        val backdropPath = imageObject?["original"]?.jsonPrimitive?.content?.toString()
        val premiered = show["premiered"]?.jsonPrimitive?.content?.toString()
        val releaseDate = premiered?.let { parseDate(it) }
        val language = show["language"]?.jsonPrimitive?.content?.toString()
        val typeString = show["type"]?.jsonPrimitive?.content?.toString()
        val mediaType = when (typeString) {
            "Scripted" -> MediaItem.MediaType.SERIES
            "Miniseries" -> MediaItem.MediaType.SERIES
            "Documentary" -> MediaItem.MediaType.OTHER
            "Reality" -> MediaItem.MediaType.OTHER
            "Talk Show" -> MediaItem.MediaType.OTHER
            "News" -> MediaItem.MediaType.OTHER
            "Sports" -> MediaItem.MediaType.OTHER
            else -> MediaItem.MediaType.OTHER
        }
        val runtime = show["runtime"]?.jsonPrimitive?.content?.toString()?.toIntOrNull()
        val externals = show["externals"] as? JsonObject
        val imdbId = externals?["imdb"]?.jsonPrimitive?.content?.toString()
        val thetvdbId = externals?["thetvdb"]?.jsonPrimitive?.content?.toString()
        val tmdbId = externals?["tmdb"]?.jsonPrimitive?.content?.toString()

        return MediaMetadata(
            id = id,
            externalId = id,
            externalSource = sourceName,
            title = name,
            originalTitle = name,
            overview = summary?.takeIf { it.isNotBlank() },
            posterPath = posterPath,
            backdropPath = backdropPath,
            releaseDateEpochMs = releaseDate,
            rating = averageRating,
            voteCount = null,
            genres = genres,
            type = mediaType,
            seasonNumber = null,
            episodeNumber = null,
            seriesId = null,
            durationMinutes = runtime,
            language = language,
            imdbId = imdbId,
            thetvdbId = thetvdbId,
            tmdbId = tmdbId
        )
    }

    private fun mapEpisodeToMetadata(episode: JsonObject, showId: String): MediaMetadata? {
        val id = episode["id"]?.jsonPrimitive?.content?.toString() ?: return null
        val name = episode["name"]?.jsonPrimitive?.content?.toString() ?: return null
        val rawSummary = episode["summary"]?.jsonPrimitive?.content?.toString()
        val summary = rawSummary?.replace(Regex("<br */?>"), "\n")?.replace(Regex("<[^>]*>"), "")?.trim()
        val season = episode["season"]?.jsonPrimitive?.content?.toString()?.toIntOrNull()
        val number = episode["number"]?.jsonPrimitive?.content?.toString()?.toIntOrNull()
        val airdate = episode["airdate"]?.jsonPrimitive?.content?.toString()
        val releaseDate = airdate?.let { parseDate(it) }
        val imageObject = episode["image"] as? JsonObject
        val posterPath = imageObject?["medium"]?.jsonPrimitive?.content?.toString()
        val ratingObject = episode["rating"] as? JsonObject
        val averageRating = ratingObject?["average"]?.jsonPrimitive?.content?.toString()?.toDoubleOrNull()
        val runtime = episode["runtime"]?.jsonPrimitive?.content?.toString()?.toIntOrNull()

        return MediaMetadata(
            id = id,
            externalId = id,
            externalSource = sourceName,
            title = name,
            originalTitle = name,
            overview = summary?.takeIf { it.isNotBlank() },
            posterPath = posterPath,
            backdropPath = null,
            releaseDateEpochMs = releaseDate,
            rating = averageRating,
            voteCount = null,
            genres = emptyList(),
            type = MediaItem.MediaType.EPISODE,
            seasonNumber = season,
            episodeNumber = number,
            seriesId = showId,
            durationMinutes = runtime,
            language = null
        )
    }

    private fun parseDate(dateString: String): Long? {
        return try {
            dateFormat.get()?.parse(dateString)?.time
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        fun create(): TvmazeClient {
            val client = HttpClient(OkHttp) {
                install(DefaultRequest) {
                    header("Accept", "application/json")
                    header("User-Agent", "EntenCenterPlus/1.0")
                }
            }
            return TvmazeClient(client)
        }
    }
}

package de.entencenter.core.data.metadata

import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.Trailer
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class WikipediaSearchResponse(
    @SerialName("batchcomplete") val batchcomplete: String? = null,
    @SerialName("query") val query: WikipediaQuery? = null
)

@Serializable
private data class WikipediaQuery(
    @SerialName("search") val search: List<WikipediaSearchResult> = emptyList()
)

@Serializable
data class WikipediaSearchResult(
    @SerialName("pageid") val pageid: Int,
    @SerialName("title") val title: String,
    @SerialName("snippet") val snippet: String? = null
)

@Serializable
private data class WikipediaPageResponse(
    @SerialName("batchcomplete") val batchcomplete: String? = null,
    @SerialName("query") val query: WikipediaPages? = null
)

@Serializable
private data class WikipediaPages(
    @SerialName("pages") val pages: Map<String, WikipediaPage> = emptyMap()
)

@Serializable
data class WikipediaPage(
    @SerialName("pageid") val pageid: Int,
    @SerialName("title") val title: String,
    @SerialName("extract") val extract: String? = null,
    @SerialName("thumbnail") val thumbnail: WikipediaThumbnail? = null,
    @SerialName("pageimage") val pageimage: String? = null
)

@Serializable
data class WikipediaThumbnail(
    @SerialName("source") val source: String,
    @SerialName("width") val width: Int,
    @SerialName("height") val height: Int
)

data class WikipediaMetadata(
    val title: String,
    val extract: String?,
    val imageUrl: String?,
    val pageUrl: String
)

@Singleton
class WikipediaClient @Inject constructor(
    private val httpClient: HttpClient
) : MetadataClient {

    override val sourceId: String = "wikipedia"
    override val sourceName: String = "Wikipedia (DE)"
    override val supportsTrailers: Boolean = false

    private val apiUrl = "https://de.wikipedia.org/w/api.php"
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun <T : Any> get(parameters: Map<String, String>): T {
        val query = parameters.entries.joinToString("&") { (key, value) ->
            "$key=${URLEncoder.encode(value, StandardCharsets.UTF_8.name())}"
        }
        val url = "$apiUrl?action=query&format=json&origin=*&$query"
        val response = httpClient.get(url) {
            header("User-Agent", "EntenCenterPlus/1.0 (https://entencenter.example; de)")
            header("Accept", "application/json")
        }
        return json.decodeFromString(response.bodyAsText())
    }

    override suspend fun search(query: String, mediaType: MediaItem.MediaType?, limit: Int): Result<List<MediaMetadata>> {
        return try {
            require(query.isNotBlank()) { "Suchbegriff darf nicht leer sein" }
            require(limit in 1..100) { "Limit muss zwischen 1 und 100 liegen" }

            val response: WikipediaSearchResponse = get(
                mapOf(
                    "list" to "search",
                    "srsearch" to query,
                    "srlimit" to limit.toString(),
                    "srprop" to "snippet|title|pageid"
                )
            )
            val results = response.query?.search ?: emptyList()
            Result.success(results.map { item ->
                MediaMetadata(
                    id = item.pageid.toString(),
                    title = item.title,
                    description = item.snippet,
                    imageUrl = null,
                    mediaType = mediaType,
                    source = sourceId,
                    sourceId = item.pageid.toString()
                )
            })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDetails(externalId: String, mediaType: MediaItem.MediaType?): Result<MediaMetadata?> {
        return try {
            require(externalId.isNotBlank()) { "Titel darf nicht leer sein" }

            val response: WikipediaPageResponse = get(
                mapOf(
                    "prop" to "extracts|pageimages",
                    "titles" to externalId,
                    "exintro" to "1",
                    "explaintext" to "1",
                    "exlimit" to "1",
                    "pithumbsize" to "320",
                    "pilimit" to "1"
                )
            )
            val page = response.query?.pages?.values?.firstOrNull() ?: return Result.success(null)
            Result.success(
                MediaMetadata(
                    id = page.pageid.toString(),
                    title = page.title,
                    description = page.extract,
                    imageUrl = page.thumbnail?.source,
                    mediaType = mediaType,
                    source = sourceId,
                    sourceId = page.pageid.toString()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getTrailers(externalId: String, mediaType: MediaItem.MediaType?): Result<List<Trailer>> {
        return Result.success(emptyList())
    }

    override suspend fun isAvailable(): Result<Boolean> {
        return try {
            httpClient.get("$apiUrl?action=query&format=json&origin=*&meta=siteinfo&siprop=general") {
                header("User-Agent", "EntenCenterPlus/1.0 (https://entencenter.example; de)")
            }
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

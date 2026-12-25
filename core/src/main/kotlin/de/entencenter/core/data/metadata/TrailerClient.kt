package de.entencenter.core.data.metadata

import de.entencenter.core.data.model.Trailer
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class TrailerClient(
    private val httpClient: HttpClient,
    private val apiKey: String,
    private val baseUrl: String = "https://api.themoviedb.org/3"
) {

    /**
     * Ruft alle verfügbaren Trailer für ein Medium von TMDB ab.
     *
     * @param mediaId   TMDB-ID des Mediums
     * @param mediaType "movie" oder "tv" (Standard: "movie")
     * @return Liste von Trailer-Objekten, niemals null (kann leer sein)
     */
    suspend fun getTrailers(mediaId: String, mediaType: String = "movie"): List<Trailer> {
        require(mediaId.isNotBlank()) { "mediaId darf nicht leer sein" }
        require(mediaType.isNotBlank()) { "mediaType darf nicht leer sein" }

        val response: HttpResponse = httpClient.get("$baseUrl/$mediaType/$mediaId/videos") {
            accept(ContentType.Application.Json)
            parameter("api_key", apiKey)
            parameter("language", "de-DE")
        }

        if (!response.status.isSuccess()) {
            throw TrailerClientException(
                "TMDB Trailer-Anfrage fehlgeschlagen für $mediaType/$mediaId: ${response.status}",
                response.status.value
            )
        }

        val text: String = response.bodyAsText()
        val element = Json.parseToJsonElement(text)
        val json: JsonObject = element as? JsonObject ?: return emptyList()
        val results: JsonArray = json["results"] as? JsonArray ?: return emptyList()

        return results.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val key = (obj["key"] as? JsonPrimitive)?.content ?: return@mapNotNull null
            Trailer(
                id = key,
                name = (obj["name"] as? JsonPrimitive)?.content ?: "Trailer",
                site = (obj["site"] as? JsonPrimitive)?.content ?: "YouTube",
                size = (obj["size"] as? JsonPrimitive)?.content ?: "1080p",
                type = (obj["type"] as? JsonPrimitive)?.content ?: "Trailer",
                isOfficial = (obj["official"] as? JsonPrimitive)?.booleanOrNull() ?: false,
                publishedAt = (obj["published_at"] as? JsonPrimitive)?.content ?: "",
                url = buildTrailerUrl((obj["site"] as? JsonPrimitive)?.content, key)
            )
        }
    }

    /**
     * Gibt die URL des besten verfügbaren Trailers zurück (offizieller YouTube-Trailer bevorzugt).
     */
    suspend fun getTrailerUrl(mediaId: String, mediaType: String = "movie"): String? {
        val trailers = getTrailers(mediaId, mediaType)
        return trailers.firstOrNull { it.isOfficial && it.site.equals("YouTube", ignoreCase = true) }
            ?.url
            ?: trailers.firstOrNull { it.site.equals("YouTube", ignoreCase = true) }
            ?.url
    }

    private fun buildTrailerUrl(site: String?, key: String): String {
        return when (site?.lowercase()) {
            "youtube" -> "https://www.youtube.com/watch?v=$key"
            "vimeo" -> "https://vimeo.com/$key"
            else -> "https://www.youtube.com/watch?v=$key"
        }
    }

    fun getTrailersFlow(mediaId: String, mediaType: String = "movie"): Flow<List<Trailer>> = callbackFlow {
        try {
            val trailers = getTrailers(mediaId, mediaType)
            send(trailers)
            close()
        } catch (e: Exception) {
            close(e)
        }
    }

    companion object {
        fun create(httpClient: HttpClient, apiKey: String): TrailerClient =
            TrailerClient(httpClient, apiKey)
    }
}

class TrailerClientException(message: String, val statusCode: Int = 0) : Exception(message)

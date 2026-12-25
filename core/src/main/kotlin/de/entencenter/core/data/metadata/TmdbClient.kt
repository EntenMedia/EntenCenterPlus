package de.entencenter.core.data.metadata

import android.content.Context
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.security.CredentialStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.features.json.JsonFeature
import io.ktor.client.features.json.serializer.JsonSerializer
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.Result
import kotlin.runCatching

const val TMDB_API_BASE_URL = "https://api.themoviedb.org/3"
const val TMDB_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"
const val TMDB_LANGUAGE = "de-DE"

@Serializable
data class TmdbMovie(
    val id: Int,
    val title: String,
    val original_title: String?,
    val overview: String?,
    val poster_path: String?,
    val backdrop_path: String?,
    val release_date: String?,
    val vote_average: Double?,
    val vote_count: Int?,
    val genre_ids: List<Int>,
    val adult: Boolean,
    val original_language: String?,
    val popularity: Double?,
    val runtime: Int?,
    val tagline: String?,
) {
    val originalTitle: String? get() = original_title
    val posterUrl: String? get() = poster_path?.let { "$TMDB_IMAGE_BASE_URLw500$it" }
    val backdropUrl: String? get() = backdrop_path?.let { "$TMDB_IMAGE_BASE_URLw1280$it" }
    val releaseDate: String? get() = release_date
}

@Serializable
data class TmdbTvShow(
    val id: Int,
    val name: String,
    val original_name: String?,
    val overview: String?,
    val poster_path: String?,
    val backdrop_path: String?,
    val first_air_date: String?,
    val vote_average: Double?,
    val vote_count: Int?,
    val genre_ids: List<Int>,
    val adult: Boolean,
    val original_language: String?,
    val popularity: Double?,
    val episode_run_time: List<Int>?,
    val tagline: String?,
    val number_of_seasons: Int?,
    val number_of_episodes: Int?,
) {
    val originalTitle: String? get() = original_name
    val posterUrl: String? get() = poster_path?.let { "$TMDB_IMAGE_BASE_URLw500$it" }
    val backdropUrl: String? get() = backdrop_path?.let { "$TMDB_IMAGE_BASE_URLw1280$it" }
    val releaseDate: String? get() = first_air_date
    val runtime: Int? get() = episode_run_time?.firstOrNull()
}

@Serializable
data class TmdbTrailer(
    val id: String,
    val key: String,
    val name: String,
    val site: String,
    val size: Int?,
    val type: String?,
    val official: Boolean,
    val published_at: String?,
) {
    val youtubeUrl: String? get() = if (site.equals("YouTube", ignoreCase = true)) "https://www.youtube.com/watch?v=$key" else null
    val publishedAt: String? get() = published_at
}

@Serializable
data class TmdbSearchResponse<T>(
    val page: Int,
    val results: List<T>,
    val total_pages: Int,
    val total_results: Int
)

@Serializable
data class TmdbVideosResponse(
    val id: Int,
    val results: List<TmdbTrailer>
)

@Serializable
data class TmdbGenre(
    val id: Int,
    val name: String
)

@Serializable
data class TmdbGenreList(
    val genres: List<TmdbGenre>
)

@Singleton
class TmdbClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val credentialStore: CredentialStore,
    private val json: Json
) : MetadataClient {

    private val client = HttpClient(OkHttp) {
        install(JsonFeature) {
            serializer = JsonSerializer(json)
        }
    }

    private val apiKey: String
        get() = credentialStore.getTmdbApiKey() ?: ""

    override val sourceId: String = "tmdb"
    override val sourceName: String = "The Movie Database"
    override val supportsTrailers: Boolean = true

    override suspend fun isAvailable(): Result<Boolean> = runCatching {
        if (apiKey.isBlank()) {
            false
        } else {
            val response: HttpResponse = client.get("$TMDB_API_BASE_URL/configuration") {
                header("Authorization", "Bearer $apiKey")
            }
            response.status.isSuccess()
        }
    }

    override suspend fun search(
        query: String,
        mediaType: MediaItem.MediaType?,
        limit: Int
    ): Result<List<MediaMetadata>> = runCatching {
        withContext(Dispatchers.Default) {
            val results = mutableListOf<MediaMetadata>()
            val types = when (mediaType) {
                null -> listOf(MediaItem.MediaType.MOVIE, MediaItem.MediaType.TV)
                else -> listOf(mediaType)
            }
            for (type in types) {
                when (type) {
                    MediaItem.MediaType.MOVIE -> {
                        val response: TmdbSearchResponse<TmdbMovie> = client.get("$TMDB_API_BASE_URL/search/movie") {
                            header("Authorization", "Bearer $apiKey")
                            parameter("query", query)
                            parameter("language", TMDB_LANGUAGE)
                            parameter("page", "1")
                            parameter("include_adult", "false")
                        }
                        results.addAll(response.results.map { it.toMediaMetadata(MediaCategory.MOVIE) })
                    }
                    MediaItem.MediaType.TV -> {
                        val response: TmdbSearchResponse<TmdbTvShow> = client.get("$TMDB_API_BASE_URL/search/tv") {
                            header("Authorization", "Bearer $apiKey")
                            parameter("query", query)
                            parameter("language", TMDB_LANGUAGE)
                            parameter("page", "1")
                        }
                        results.addAll(response.results.map { it.toMediaMetadata(MediaCategory.TV) })
                    }
                }
            }
            results.take(limit)
        }
    }

    private fun TmdbMovie.toMediaMetadata(category: MediaCategory): MediaMetadata {
        return MediaMetadata(
            id = id.toString(),
            title = title,
            originalTitle = original_title,
            category = category,
            overview = overview,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            releaseDate = release_date,
            rating = vote_average,
            voteCount = vote_count,
            genreIds = genre_ids,
            adult = adult,
            originalLanguage = original_language,
            popularity = popularity,
            runtime = runtime,
            tagline = tagline,
            sourceId = sourceId,
            sourceName = sourceName
        )
    }

    private fun TmdbTvShow.toMediaMetadata(category: MediaCategory): MediaMetadata {
        return MediaMetadata(
            id = id.toString(),
            title = name,
            originalTitle = original_name,
            category = category,
            overview = overview,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            releaseDate = first_air_date,
            rating = vote_average,
            voteCount = vote_count,
            genreIds = genre_ids,
            adult = adult,
            originalLanguage = original_language,
            popularity = popularity,
            runtime = episode_run_time?.firstOrNull(),
            tagline = tagline,
            sourceId = sourceId,
            sourceName = sourceName
        )
    }
}
